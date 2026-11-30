# BIP-39 Explorer on Android

BIP-39 Explorer for Android is the explorer you know from the browser — Map,
Tree, Path, the letters-and-sound strip — as an app on your phone. It never
touches the network: the app does not hold Android's network permission at
all, so the system itself refuses it any connection.

## Install the app

Every [release](https://github.com/chinmay28/bip39-explorer/releases) attaches
it as `bip39-explorer.apk`, and the latest is always at:

```
https://github.com/chinmay28/bip39-explorer/releases/latest/download/bip39-explorer.apk
```

Open that address on the phone, download the APK, and open it. Android asks
once to let your browser install apps; allow it. A newer release installs over
the old one. The release lists the APK's SHA-256 in `SHA256SUMS` if you want to
check what you downloaded.

It needs Android 10 or newer.

## The first screen

The first time you open the app it asks *where is your explorer?*, with two
cards:

- **Run on this phone** — the whole explorer, native, on the phone. Nothing to
  set up. Pick it and tap **Continue**.
- **Connect to a server** — you run the self-hosted `bip39-explorer` server on
  a Raspberry Pi, a desktop or a server, and want to use that. Type its
  address (`192.168.1.20`, `pi.local:8788` or `https://words.example.com`; a
  bare host means `http://` on the server's port 8788) and tap
  **Open in browser**.

  The app does **not** connect to your server. It has no network permission,
  and it keeps it that way: it hands the address to the phone's browser, the
  way tapping a link would, and the explorer opens there. That also means
  there is no "find servers on this network" button — finding them would take
  the network.

The app remembers your choice. In phone mode it opens straight on the
explorer. In server mode it opens on this screen with your server chosen and
its address filled in — one tap opens it in the browser, and the phone
explorer is the other card. The line under the button says which mode you are
in (*Now: on this phone*, *Now: server · pi.local:8788*).

## Switching

Switching is one tap either way, and it never loses anything: the address is
remembered while you use the phone explorer, and the phone explorer keeps no
data that could be lost.

- **From the phone explorer to your server:** the screen icon in the top bar
  (*Open my server*). With an address remembered it opens it in the browser at
  once; the first time, it asks for the address — **Back** returns you to the
  explorer as you left it.
- **From server mode to the phone:** pick **Run on this phone** on the first
  screen.
- **From the launcher:** long-press the app's icon for **My server** and
  **On this phone** (and **About**).

## The phone explorer

The same screens as the web app, in the same colours, light or dark with the
phone's theme: the search, the trail of words you visited, the Map, Tree and
Path views (the tab bar at the bottom switches them), the word card, the
letters-and-sound strip, the legend of the seven relation families and the
footnote. It opens on *bird*, in Tree — on a phone the map wants more width
than a column gives it.

- **Search** finds a word by spelling and by sound: an exact word, a prefix,
  a substring, a slip of one or two keys, a word that sounds the same, or the
  letters in order (`dscvr` → *discover*). Each hit says why it matched.
- **Map** puts the word in the middle and its relations on spokes, each
  coloured by its family. Tap a word to move to it, its **+** to open its own
  links.
- **Tree** unrolls the same links as far down as you choose (*1 deep* to
  *4 deep*); *stay on topic* keeps deep branches from drifting.
- **Path** finds the strongest chain of relations from the current word to a
  second one.
- **The word card** shows its definition, its **index, hex and eleven bits**,
  its topic and the words two steps out. The bits stop at the word.
- **Letters and sound** (spelling, sound-alikes, one edit away, rhymes) is
  computed live and kept visibly apart from meaning, as on the web.

Every number and every link comes from the same committed index as the web
app (`data/semantic-index.json`, inside the APK), worked through the same
rules, so the phone and the page always agree.

Not in the phone explorer yet: nothing — everything the web explorer does is
there.

## What the app does for your privacy

- **No network.** No permission, so no sockets at all; nothing to turn off.
- **Your keyboard is asked not to learn.** Every word you type here is a
  BIP-39 word, and keyboards that learn often sync what they learn. Every
  field asks for incognito typing and no suggestions (Gboard and most others
  honour it; Gboard shows its incognito icon), with autocorrect and capitals
  off.
- **Nothing is kept.** The app remembers only the mode and your server's
  address, and Android backup is off.

## About

Tap the ⓘ in the explorer's top bar, or long-press the app's icon and tap
**About**. The About screen shows the version (`vYEAR.MONTH.BUILD`), what the
app does and does not do, a link to the source, and the developer badge: tap
it for the full badge, thrown up over the screen for three seconds (tap again
or press Back to end it early). The same badge sits in the explorer's top bar
and at the foot of the first screen.

## Safety

There is nowhere in the app to type a seed phrase — the bits view stops at a
single word, the search and path fields take one word's worth of letters, and
the address field refuses anything with a space in it — and there never will
be. The app takes no shared text and has no share target. **Never type a real
seed phrase into anything.**

Screenshots are allowed on purpose: everything on screen is the public BIP-39
list and what its words mean.

## Building it yourself

```bash
cd apps/android && ./gradlew :core:test :app:lintDebug :app:assembleRelease
```

It needs JDK 17+ and the Android SDK; nothing from the web build. How the app
is put together, and why, is in
[`apps/android/README.md`](../apps/android/README.md).
