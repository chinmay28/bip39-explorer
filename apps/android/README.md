# BIP-39 Explorer for Android

Two modes behind SAND Vault's two-card first screen, and no network
permission in either. Using it is in the [guide](../../docs/android.md); this
page is how it is put together and why.

```
 ┌──────────────────────────── the phone ─────────────────────────────┐
 │  MainActivity (Compose, navigation-compose)                         │
 │   ├─ "setup"     SetupScreen — Connect to a server | Run on this phone
 │   │                 │ ServerAddress.parse → ACTION_VIEW ──▶ the phone's
 │   │                 │                                      browser ──▶ your
 │   │                 │                                      server
 │   └─ "explorer"  ExplorerScreen — Map · Tree · Path, card, letters  │
 │                     ▲ :core Graphs, Letters, Tree, Orbit, PathQuery │
 │                     │ ExplorerData ◀── assets/semantic-index.json   │
 │  ModeStore (two prefs) ◀── :core ModeSwitch decides every switch    │
 │  AboutActivity + DevFlash                                           │
 └─────────────────────────────────────────────────────────────────────┘
          no INTERNET permission: no sockets at all
```

## The rule that shapes it: no permissions

The app makes no network requests, and the strongest way to say so is that
it cannot: the manifest requests nothing and removes `INTERNET` and
`ACCESS_NETWORK_STATE` should a library ever ask, and without `INTERNET`
Android gives the process no sockets. `check<Variant>Permissions` reads the
*merged* manifest and fails `assemble`, `lint` and `check` if it requests
anything beyond AndroidX's own `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; CI
checks the built APK again with `aapt2 dump permissions`.

That decides what **Connect to a server** can be. SAND Vault's server card
opens the server in an origin-locked web view, which needs `INTERNET`; this
app will not hold it. So the card says plainly that the app never touches the
network, takes the address, checks it (`core/ServerAddress`: `http`/`https`
only, a host, no user info or fragment, no whitespace — so a row of words can
never pass as an address — and a bare host gets `http://` and the server's
port 8788), and hands it to the phone's browser with an explicit
`ACTION_VIEW` + `CATEGORY_BROWSABLE` (`Browser.kt`). Starting another app's
activity needs no permission; the browser has a network of its own, and the
hand-off is one the person sees. There is no LAN discovery for the same
reason.

## Run on this phone: a native explorer

The phone explorer is Jetpack Compose + Material 3, painted with the web
client's own tokens. It is not the web page: the APK carries no HTML, no web
view and no `WebViewAssetLoader` any more.

**The data** is `data/semantic-index.json`, copied byte for byte into the
APK's assets by the `bundleIndex` Gradle task (the same file the web bundle
inlines) and parsed once per process, off the main thread, by
`core/SemanticIndex` (with a small dependency-free JSON reader, `core/Json`).
Nothing is fetched and nothing is written: the explorer has no user data, so
there is nothing to import or export.

**The engine is ported, rule for rule, into `:core`** — plain Kotlin, no
Android, JVM-tested — and held to the web's by tests that run against the
repository's own files:

| `:core` | ports | held by |
|---|---|---|
| `Graphs` | `apps/web/src/lib/graph.ts` (mirror + inverse labels, coherence, children per level, strongest path, two steps out, groups) | `GraphTest`: every case of `graph.test.ts`, on its ten-word fixture |
| `Letters` | `apps/web/src/lib/letters.ts` (sound key, Damerau distance, the search ladder, letter neighbours) | `LettersTest`: every case of `letters.test.ts`, over `data/english.txt` |
| `Tree` | `buildRows` / `keysToDepth` in `Tree.tsx` | `GraphTest` |
| `Orbit` | the map's hand-made layout in `Orbit.tsx` (spoke angles, metrics, frame) | `OrbitTest` |
| `PathQuery` | the Path view's answers in `PathFinder.tsx` | `OrbitTest` |
| `Bits`, `Relations` | `bits.ts`, `relations.ts` (the seven families) | `BitsTest`, `SemanticIndexTest` |
| `WebTokens` | the colour tokens in `apps/web/src/styles.css`, light and dark | `WebTokensTest` reads the stylesheet |

A change to the web engine is a change to make here too; the ported tests are
the contract (same inputs, same answers). The `:app` side (`ui/`) only lays
out and paints: the map is drawn on a `Canvas` from `Orbit`'s scene, taps are
mapped back into scene coordinates, and the Tree is the same graph as rows
for a screen reader.

**The look** follows the web app: monospace for every word and number, the
12dp radius, the seven relation hues used for information only (the colour
says what kind of knowledge an edge is, the label which relation), meaning and
spelling/sound in visibly separate places, light or dark from the system.

**Keyboard privacy.** The whole app is wrapped once in `ui/PrivateKeyboard`
(`InterceptPlatformTextInput`), which adds `IME_FLAG_NO_PERSONALIZED_LEARNING`
and, on text fields, `TYPE_TEXT_FLAG_NO_SUGGESTIONS` to every input
connection (`core/KeyboardPrivacy`), so a field added later cannot forget.
The fields also turn autocorrect and capitals off. Word fields take at most 24
characters.

## Modes and switching

`core/ModeSwitch` makes every mode decision and is unit-tested
(`ModeSwitchTest`); `ModeStore` keeps its `ModeState` — the mode and the
server's address — in two private preferences, and switching never clears
either.

- First launch: the choice. Phone mode: the explorer. Server mode: the first
  screen with the server chosen and its address filled in — the app cannot
  show the server itself, so this is where server mode starts from, with the
  phone card one tap away.
- *Open my server* in the explorer's top bar: the remembered address goes to
  the browser at once; with none, the first screen asks for it, and Back
  returns to the explorer unchanged (the state only changes once an address
  is accepted).
- Launcher shortcuts `OPEN_SERVER` (*My server*) and `RUN_ON_PHONE`
  (*On this phone*) run the same decisions, plus *About*.

## Native where it pays

- **About screen and the developer badge.** `AboutActivity`: version from
  `BuildConfig`, the badge in a 44dp target, and the full-screen flash done
  natively (`DevFlash`, and its Compose twin `ui/DevFlashOverlay` on the first
  screen and in the explorer's top bar, both on `core/DevFlashTimeline`, a
  port of the page's CSS keyframes and cubic-béziers, with the screen behind
  blurred on Android 12+). With animations off in system settings the badge is
  shown still.

Deliberately **not** built: a share target, any field that takes a phrase,
LAN discovery, downloads. And **no `FLAG_SECURE`**: the screen only ever shows
the public wordlist and a graph of what its words mean, with nowhere to type
a phrase. Blocking screenshots would protect nothing and would imply a secret
the design ensures is never there.

## The icon

Every launcher icon is derived from the web app's `apps/web/public/icon-512.png`
(a full-bleed square: the teal plate and three bars) by
`server/cmd/bip39-icons` (`npm run icons`), and `go test ./cmd/bip39-icons`
fails if a committed copy has drifted, or if any `@drawable/`/`@mipmap/`
reference names a missing file. Never edit a derived file by hand.

| File | Shape |
|---|---|
| `mipmap-*/ic_launcher.png` | 48dp, corners rounded at 7/32 of the width (the favicon's `rx`), on transparency |
| `mipmap-*/ic_launcher_foreground.png`, `mipmap-anydpi/ic_launcher.xml`, `values/ic_launcher_background.xml` | adaptive: the artwork filling the 72dp a launcher shows, over its own plate colour |
| `mipmap-*/ic_launcher_monochrome.png` | the bars alone, for Android 13 themed icons |
| `drawable-nodpi/bip_logo.png` | the mark on the first screen, the explorer's top bar and the About screen |
| `drawable-nodpi/dev_badge*.png` | copied verbatim from `apps/web/src/assets/` |

The app posts no notifications, so it has no status-bar icon.

## Code layout

```
apps/android/
├── core/   plain Kotlin, JVM-tested, no Android:
│           the engine — SemanticIndex, Json, Graphs, Letters, Tree, Orbit,
│           PathQuery, Bits, Relations, WebTokens; the modes — AppMode,
│           ModeSwitch, ServerAddress; KeyboardPrivacy, DevFlashTimeline
└── app/    the Android shell: MainActivity, ModeStore, Browser, ExplorerData,
            ui/ (Theme, SetupScreen, ExplorerScreen, MapView, TreeView,
            PathView, WordCard, Pieces, PrivateKeyboard, DevFlash, Icons),
            AboutActivity, DevFlash
```

```bash
./gradlew -PcoreOnly :core:test                     # no Android SDK needed
./gradlew :core:test :app:lintDebug :app:assembleRelease
```

The build needs nothing from the web build: `:app` copies the committed index,
and `:core`'s tests read the repository's files in place.

The version is `-PappVersionName` (the release's `vYEAR.MONTH.PATCH`) and
`-PappVersionCode` (the commit count, which only grows); a local build is
`dev`, code 1. Releases are signed with one fixed key, read from the `ANDROID_KEYSTORE_BASE64`
and `ANDROID_KEYSTORE_PASSWORD` repository secrets (a PKCS12 keystore, alias
`harbor`, shared by every Harbor app), so each release installs over the last.
A build without them, any local build included, falls back to the debug key.
