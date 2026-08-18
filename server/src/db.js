'use strict';

/**
 * SQLite access layer.
 *
 * Uses Node's built-in `node:sqlite` so the server has zero native dependencies
 * and installs with a plain `npm install` on any machine.
 *
 * Columns are camelCase to match the JSON the Android client expects, so rows
 * can be returned almost as-is. List/object fields are stored as JSON text and
 * expanded by `hydrate()`.
 */

const { DatabaseSync } = require('node:sqlite');
const path = require('path');
const fs = require('fs');

const DB_PATH = process.env.DATABASE_PATH
  || path.join(__dirname, '..', 'data', 'heroverse.db');

fs.mkdirSync(path.dirname(DB_PATH), { recursive: true });

const db = new DatabaseSync(DB_PATH);

db.exec('PRAGMA journal_mode = WAL');
db.exec('PRAGMA foreign_keys = ON');

const SCHEMA = `
CREATE TABLE IF NOT EXISTS universes (
  id                TEXT PRIMARY KEY,
  name              TEXT NOT NULL,
  code              TEXT NOT NULL,
  tagLine           TEXT DEFAULT '',
  description       TEXT DEFAULT '',
  debutYear         INTEGER DEFAULT 0,
  keyCharacterIds   TEXT DEFAULT '[]',
  totalMoviesCount  INTEGER DEFAULT 0,
  totalShowsCount   INTEGER DEFAULT 0,
  timelineType      TEXT DEFAULT ''
);

CREATE TABLE IF NOT EXISTS teams (
  id                  TEXT PRIMARY KEY,
  name                TEXT NOT NULL,
  universe            TEXT NOT NULL,
  leader              TEXT DEFAULT '',
  headquarters        TEXT DEFAULT '',
  firstAppearance     TEXT DEFAULT '',
  description         TEXT DEFAULT '',
  memberCharacterIds  TEXT DEFAULT '[]',
  keyMembers          TEXT DEFAULT '[]',
  featuredMediaIds    TEXT DEFAULT '[]',
  motto               TEXT DEFAULT ''
);

CREATE TABLE IF NOT EXISTS characters (
  id                TEXT PRIMARY KEY,
  name              TEXT NOT NULL,
  realName          TEXT DEFAULT '',
  aliases           TEXT DEFAULT '[]',
  universe          TEXT NOT NULL,
  alignment         TEXT NOT NULL,
  popularityScore   INTEGER DEFAULT 0,
  firstAppearance   TEXT DEFAULT '',
  biography         TEXT DEFAULT '',
  powers            TEXT DEFAULT '[]',
  powerLevel        INTEGER DEFAULT 0,
  weaponsAndGear    TEXT DEFAULT '[]',
  affiliations      TEXT DEFAULT '[]',
  enemies           TEXT DEFAULT '[]',
  allies            TEXT DEFAULT '[]',
  comicOrigin       TEXT DEFAULT '',
  featuredMediaIds  TEXT DEFAULT '[]',
  quote             TEXT DEFAULT '',
  accentColor       INTEGER DEFAULT 0,
  creators          TEXT DEFAULT '',
  equipment         TEXT DEFAULT '[]'
);

CREATE TABLE IF NOT EXISTS media (
  id                  TEXT PRIMARY KEY,
  title               TEXT NOT NULL,
  tagLine             TEXT DEFAULT '',
  overview            TEXT DEFAULT '',
  releaseYear         INTEGER DEFAULT 0,
  releaseDate         TEXT DEFAULT '',
  rating              REAL DEFAULT 0,
  votesCount          TEXT DEFAULT '',
  durationMinutes     INTEGER DEFAULT 0,
  genres              TEXT DEFAULT '[]',
  type                TEXT NOT NULL,
  universe            TEXT NOT NULL,
  characterIds        TEXT DEFAULT '[]',
  villainIds          TEXT DEFAULT '[]',
  teamIds             TEXT DEFAULT '[]',
  trailerTitle        TEXT DEFAULT '',
  trailerDuration     TEXT DEFAULT '',
  trailerUrl          TEXT DEFAULT '',
  timelineYear        INTEGER DEFAULT 0,
  storyOrderNumber    INTEGER DEFAULT 0,
  releaseOrderNumber  INTEGER DEFAULT 0,
  phaseOrEra          TEXT DEFAULT '',
  seasonsCount        INTEGER DEFAULT 1,
  episodesCount       INTEGER DEFAULT 1,
  isUpcoming          INTEGER DEFAULT 0,
  isTrending          INTEGER DEFAULT 0,
  isFeaturedHero      INTEGER DEFAULT 0,
  posterColorSeed     INTEGER DEFAULT 0,
  director            TEXT DEFAULT '',
  studio              TEXT DEFAULT '',
  boxOffice           TEXT DEFAULT '',
  ageRating           TEXT DEFAULT '',
  backdropKey         TEXT DEFAULT ''
);

CREATE TABLE IF NOT EXISTS media_cast (
  mediaId       TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE,
  ord           INTEGER NOT NULL,
  actorName     TEXT NOT NULL,
  characterName TEXT NOT NULL,
  roleType      TEXT DEFAULT 'Main Cast',
  PRIMARY KEY (mediaId, ord)
);

CREATE TABLE IF NOT EXISTS episodes (
  mediaId        TEXT NOT NULL REFERENCES media(id) ON DELETE CASCADE,
  seasonNumber   INTEGER NOT NULL,
  episodeNumber  INTEGER NOT NULL,
  title          TEXT NOT NULL,
  runtimeMinutes INTEGER DEFAULT 0,
  airDate        TEXT DEFAULT '',
  rating         REAL DEFAULT 0,
  synopsis       TEXT DEFAULT '',
  PRIMARY KEY (mediaId, seasonNumber, episodeNumber)
);

CREATE TABLE IF NOT EXISTS users (
  id           TEXT PRIMARY KEY,
  email        TEXT NOT NULL UNIQUE,
  displayName  TEXT NOT NULL,
  passwordHash TEXT NOT NULL,
  createdAt    INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS watch_items (
  userId         TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  mediaId        TEXT NOT NULL,
  watchStatus    TEXT NOT NULL DEFAULT 'NONE',
  isFavorite     INTEGER NOT NULL DEFAULT 0,
  userRating     REAL NOT NULL DEFAULT 0,
  progressPercent INTEGER NOT NULL DEFAULT 0,
  userNotes      TEXT NOT NULL DEFAULT '',
  updatedAt      INTEGER NOT NULL,
  PRIMARY KEY (userId, mediaId)
);

CREATE INDEX IF NOT EXISTS idx_media_universe ON media(universe);
CREATE INDEX IF NOT EXISTS idx_media_type ON media(type);
CREATE INDEX IF NOT EXISTS idx_characters_universe ON characters(universe);
CREATE INDEX IF NOT EXISTS idx_watch_items_user ON watch_items(userId);
`;

db.exec(SCHEMA);

// Columns that hold JSON arrays and must be parsed on the way out.
const JSON_COLUMNS = new Set([
  'keyCharacterIds', 'memberCharacterIds', 'keyMembers', 'featuredMediaIds',
  'aliases', 'powers', 'weaponsAndGear', 'affiliations', 'enemies', 'allies',
  'equipment', 'genres', 'characterIds', 'villainIds', 'teamIds',
]);

// Columns stored as INTEGER 0/1 that should surface as real booleans.
const BOOLEAN_COLUMNS = new Set([
  'isUpcoming', 'isTrending', 'isFeaturedHero', 'isFavorite',
]);

/** Turns a raw SQLite row into the JSON shape the client consumes. */
function hydrate(row) {
  if (!row) return null;
  const out = {};
  for (const [key, value] of Object.entries(row)) {
    if (JSON_COLUMNS.has(key)) {
      try {
        out[key] = JSON.parse(value || '[]');
      } catch {
        out[key] = [];
      }
    } else if (BOOLEAN_COLUMNS.has(key)) {
      out[key] = Boolean(value);
    } else {
      out[key] = value;
    }
  }
  return out;
}

function all(sql, ...params) {
  return db.prepare(sql).all(...params).map(hydrate);
}

function get(sql, ...params) {
  return hydrate(db.prepare(sql).get(...params));
}

function run(sql, ...params) {
  return db.prepare(sql).run(...params);
}

module.exports = { db, all, get, run, hydrate, DB_PATH };
