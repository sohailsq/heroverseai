# HeroVerse

A superhero entertainment discovery app — movies, shows, characters, teams,
universes, timelines and a personal watchlist.

Two parts:

| | |
| --- | --- |
| [`app/`](app/) | Android app — Kotlin, Jetpack Compose, Material 3, Room |
| [`server/`](server/) | REST API — Node.js, Express, SQLite ([docs](server/README.md)) |

The app is **offline-first**. It ships with a full catalog compiled in, so it
works with no server at all; when the API is reachable it upgrades to the server
catalog, caches it, and syncs your watchlist to your account.

---

## How to run it

### 1. Start the backend

```bash
cd server
npm install
npm run seed
npm start
```

It prints the addresses it's reachable on. Note the **Phone** line — you need
that LAN address in the next step:

```
  Emulator:  http://10.0.2.2:4000/api/v1
  Phone:     http://192.168.0.7:4000/api/v1     <- your PC's LAN IP
```

### 2. Point the app at the backend

Create or edit `local.properties` in the project root:

```properties
# Physical phone: your PC's LAN IP, from the "Phone:" line above.
heroverse.apiBaseUrl=http://192.168.0.7:4000/

# Android emulator instead? Use this — 10.0.2.2 is the emulator's alias
# for the host machine. (This is also the default if you set nothing.)
# heroverse.apiBaseUrl=http://10.0.2.2:4000/
```

`local.properties` is gitignored, so this stays on your machine.

Your phone and PC must be on the **same Wi-Fi**, and Windows Firewall must allow
inbound connections on port 4000. If the app shows "Can't reach the HeroVerse
server", check that first — open `http://<your-lan-ip>:4000/health` in the
phone's browser to confirm.

### 3. Build and install the app

```bash
./gradlew installDebug          # with the phone plugged in, USB debugging on
```

Or just build the APK and copy it over:

```bash
./gradlew assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk
```

Android Studio also works — open the project root and press Run.

> **You already have HeroVerse installed on your phone.** That build was signed
> with a different key, so Android will refuse to install this one over it with
> `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. **Uninstall the existing app first.**
> Your watchlist lives in app storage and will be lost — create an account in
> the new build and it'll sync to the server from then on.

---

## What each part does

### Backend

Full endpoint reference in [`server/README.md`](server/README.md).

- **Catalog** — universes, teams, characters, media, cast, episodes
- **Accounts** — register / login, bcrypt + JWT
- **Watchlist sync** — last-write-wins merge on `updatedAt`
- **Discovery** — search, trending, timeline, recommendations, stats, achievements
- **Generated key art** — deterministic SVG posters and hero plates per title

No native dependencies: SQLite comes from Node's built-in `node:sqlite`, so
`npm install` never needs a C++ toolchain.

### App

- **Offline-first** — bundled catalog → cached catalog → server catalog, in that
  order of preference. The UI never blocks on a request.
- **Watchlist** — Room is the source of truth on-device; it syncs when signed in.
- **Accounts are optional.** Everything works signed out; an account only adds
  cross-device sync.

---

## Design

The redesign is built around a warm near-black ground, a molten amber primary,
and **per-universe accents** — browsing a Marvel title tints the screen red,
a DC title blue, Spider-Verse pink, and so on, via `LocalUniverseAccent`.

Key files:

| File | Role |
| --- | --- |
| [ui/theme/Color.kt](app/src/main/java/com/example/ui/theme/Color.kt) | Palette |
| [ui/theme/Type.kt](app/src/main/java/com/example/ui/theme/Type.kt) | Editorial type scale |
| [ui/theme/Theme.kt](app/src/main/java/com/example/ui/theme/Theme.kt) | Scheme + universe accent |
| [ui/components/Primitives.kt](app/src/main/java/com/example/ui/components/Primitives.kt) | Shared building blocks |
| [ui/components/Artwork.kt](app/src/main/java/com/example/ui/components/Artwork.kt) | Artwork with fallbacks |

---

## Troubleshooting

**`INSTALL_FAILED_UPDATE_INCOMPATIBLE`** — uninstall the previously installed
HeroVerse first; the signing keys differ.

**App shows bundled data, never the server's** — the app is reaching nothing.
Check `heroverse.apiBaseUrl` in `local.properties`, confirm both devices are on
the same Wi-Fi, and open `http://<lan-ip>:4000/health` in the phone's browser.
You must rebuild after changing `local.properties` — the URL is compiled in.

**`Keystore file ... debug.keystore not found`** — generate one:

```bash
keytool -genkeypair -v -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
  -validity 10950 -dname "CN=Android Debug,O=Android,C=US"
```

**Gradle can't find a JDK** — point it at Android Studio's bundled one:

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
```

---

## Notes on the build setup

Three pre-existing issues in the scaffold were fixed to make the project build
from a clean checkout; they're worth knowing about if you compare against the
original:

1. **No Gradle wrapper was committed** — `gradlew` is now generated (Gradle 9.7).
2. **KSP and the Compose compiler disagreed.** `gradle.properties` forced
   `kotlin.compiler.execution.strategy=in-process`, which made the Kotlin compile
   share a classpath with KSP; KSP loads a newer `kotlin-compiler-embeddable`,
   and the Compose plugin (2.2.10) then failed with `AbstractMethodError` on
   `CompilerPluginRegistrar.getPluginId()`. That line is now commented out.
3. **`debug.keystore` is gitignored but required.** The debug signing config now
   falls back to `~/.android/debug.keystore` when the project-local file is
   missing.
