# Changelog

Releases are `vYEAR.MONTH.PATCH` — a calendar version, where YEAR.MONTH is the
month of the release's commit and the patch number is the repository's commit
count, so `v2026.11.42` is the 42nd commit, made in November 2026. See
[`server/internal/version/version.go`](./server/internal/version/version.go).

Each section below is the body of the corresponding GitHub release. A heading
must name the version exactly: the release workflow publishes a commit only
when this file has a `## <its version>` section, refuses a tag whose commit
builds a different version, and skips a push to `main` that names none. Work
not yet released sits under `## Unreleased`, which never matches a version;
rename it to the version when cutting the release.

## v2026.11.13

### Android: run on this phone, natively — or open your server

The app now opens on SAND Vault's two-card first screen.

- **Run on this phone** is a native explorer (Kotlin, Jetpack Compose) in
  place of the embedded web page: the same screens and colours as the web app
  — search by spelling and by sound, the trail, Map, Tree and Path, the word
  card with its index, hex and eleven bits, the letters-and-sound strip, the
  seven relation families — light or dark with the system. It reads the same
  committed index, carried in the APK, through a rule-for-rule Kotlin port of
  the web engine whose tests are the web's own cases.
- **Connect to a server** opens your self-hosted explorer in the phone's
  browser. The app still holds **no network permission at all**, so it never
  connects to the server itself; it hands the address over, as a link would.
- Switching is one tap: *Open my server* in the explorer's top bar (it asks
  for the address only the first time), the other card on the first screen,
  or the new **My server** / **On this phone** launcher shortcuts. The address
  is remembered across switches.
- Every field still asks the keyboard for incognito typing with no
  suggestions; there is still nowhere to type a phrase.
- The APK no longer carries the web page, a web view or its bridge; the web
  app's in-app ⓘ hook is gone with it.

## v2026.11.11

**Downloads:** `bip39-explorer-<version>-linux-arm64` and `-linux-amd64` (the
server, with the explorer embedded), `bip39-explorer.html` (the whole explorer
in one file, for a USB stick or a machine with no network) and, new,
**`bip39-explorer.apk`** — BIP-39 Explorer for Android. On the phone, open
`https://github.com/chinmay28/bip39-explorer/releases/latest/download/bip39-explorer.apk`
and install it; a newer release installs over it. All are in `SHA256SUMS`.

### BIP-39 Explorer for Android

The explorer as an app: Map, Tree, Path and the letters-and-sound strip, the
same page as in a browser, carried inside the app. It has **no network
permission at all** — Android itself refuses it any connection — and no server
to run or set up. See [`docs/android.md`](./docs/android.md).

- Dark mode and text size follow the phone's settings.
- The keyboard is asked not to learn the words you type into the explorer
  (incognito typing, no suggestions): every one of them is a BIP-39 word.
- An About screen — long-press the icon, or the ⓘ in the explorer's header
  inside the app — shows the version and the developer badge.
- Still nowhere to type a seed phrase, no share target, nothing that takes
  pasted text.

### The developer badge in the explorer

The header now carries the developer's mark, as SandHarbor and CountRoster do:
tap it and the full badge fills the screen for three seconds. It is inlined in
the page, so the single-file build carries it too and nothing is fetched.

### Versions come from the commit

The version's year and month are now the month of the commit being built, so
there is nothing to bump when a month turns; the patch is still the commit
count. The server binary, the page and the APK of one commit report the same
version.
