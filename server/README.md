# HeroVerse API

REST backend for the HeroVerse Android app: the content catalog, user accounts,
and watchlist cloud sync.

Node 22+ and Express, with SQLite via Node's built-in `node:sqlite` — there are
**no native dependencies**, so `npm install` never needs a C++ toolchain.

---

## Quick start

```bash
cd server
npm install
npm run seed     # loads data/heroverse.json into SQLite
npm start
```

The server prints every address it can be reached on:

```
  HeroVerse API listening on port 4000
  Catalog version: 8d9fe27992039720

  Emulator:  http://10.0.2.2:4000/api/v1
  Phone:     http://192.168.1.20:4000/api/v1
  This PC:   http://localhost:4000/health
```

Check it: `curl http://localhost:4000/health`

---

## Scripts

| Command | What it does |
| --- | --- |
| `npm start` | Run the API |
| `npm run dev` | Run with auto-reload on file changes |
| `npm run seed` | Seed the catalog if empty |
| `npm run reset` | Wipe and rebuild the catalog (**user accounts are kept**) |
| `npm run extract` | Regenerate `data/heroverse.json` from the app's Kotlin dataset |

`npm run extract` parses
`app/src/main/java/com/example/data/dataset/HeroUniverseData.kt` and writes JSON.
Run it after editing the bundled Kotlin catalog, then `npm run reset`.

---

## Configuration

All optional — the defaults work for local development.

| Variable | Default | Notes |
| --- | --- | --- |
| `PORT` | `4000` | |
| `HOST` | `0.0.0.0` | Bind address; `0.0.0.0` lets a phone on the LAN connect |
| `DATABASE_PATH` | `server/data/heroverse.db` | |
| `JWT_SECRET` | dev fallback | **Set this before deploying** |
| `JWT_EXPIRES_IN` | `30d` | |
| `PUBLIC_BASE_URL` | request host | Set when behind a proxy so artwork URLs are correct |

---

## API

Base path `/api/v1`. Authenticated routes take `Authorization: Bearer <token>`.

### Catalog

| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/bootstrap` | Entire catalog + `catalogVersion` in one payload |
| `GET` | `/universes` · `/universes/:id` | Detail includes characters, media, teams |
| `GET` | `/teams` · `/teams/:id` | `?universe=MCU` filter |
| `GET` | `/characters` · `/characters/:id` | `?universe=` `?alignment=` `?q=` |
| `GET` | `/media` · `/media/:id` | `?universe=` `?type=` `?genre=` `?q=` `?sort=` `?limit=` |

`sort` accepts `rating` (default), `release`, `title`, `story`.

### Discovery

| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/search?q=` | Media, characters and teams in one response |
| `GET` | `/trending?limit=` | |
| `GET` | `/upcoming` | |
| `GET` | `/timeline?universe=&order=story\|release` | |
| `GET` | `/recommendations?limit=` | Personalised when authenticated, top-rated otherwise |

### Accounts

| Method | Path | Body |
| --- | --- | --- |
| `POST` | `/auth/register` | `{ email, password, displayName }` |
| `POST` | `/auth/login` | `{ email, password }` |
| `GET` | `/auth/me` | auth |

Passwords are bcrypt-hashed and must be at least 8 characters. Login returns the
same error for an unknown email and a wrong password, so the endpoint does not
disclose which addresses are registered.

### Watchlist — all require auth

| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/watchlist?expand=media` | |
| `PUT` | `/watchlist/:mediaId` | Upsert one entry |
| `DELETE` | `/watchlist/:mediaId` | |
| `POST` | `/watchlist/sync` | `{ items: [...] }` → merged server state |
| `GET` | `/stats` | Watch totals |
| `GET` | `/achievements` | Badge progress |

**Sync conflict rule:** last write wins on `updatedAt`. Ties keep the server
copy, so repeat syncs are idempotent. Unknown media ids are skipped, not errors.
The response returns the full merged set for the client to write back in one
transaction.

### Artwork

| Method | Path |
| --- | --- |
| `GET` | `/artwork/media/:id/poster.svg` |
| `GET` | `/artwork/media/:id/backdrop.svg` |
| `GET` | `/artwork/characters/:id/portrait.svg` |

The app ships no real poster images and shipping licensed studio artwork is not
an option, so the server renders deterministic SVG key art from each title's own
palette and metadata. Output never changes for a given id, so it is served
`immutable` and cached hard by the client.

Every media and character object in an API response is decorated with its
`posterUrl` / `backdropUrl` / `portraitUrl` at request time, built from the
request's host. That keeps rows host-agnostic: the same database works on
localhost, on a LAN IP, and behind a deployed domain with no re-seed.

---

## Data model

```
universes ── teams ── characters
                 └─── media ─── media_cast
                            └── episodes

users ─── watch_items          (user data, never touched by reseeds)
```

---

## Deploying

1. Set `JWT_SECRET` to a long random value.
2. Set `PUBLIC_BASE_URL` to the public HTTPS origin.
3. Run `npm ci && npm run seed && npm start`.
4. Point the app at it — see `heroverse.apiBaseUrl` in the root `README.md`.

`data/heroverse.db` is a single file; back it up to keep user accounts.

Two things to change before this faces real traffic: add rate limiting on
`/auth/*` (there is none, so the login endpoint is brute-forceable), and put it
behind HTTPS — the client stores its JWT in plain DataStore, which is fine for a
sandboxed bearer token but not for one travelling over cleartext.
