'use strict';

/**
 * Loads data/heroverse.json (produced by `npm run extract`) into SQLite.
 *
 *   npm run seed          -- seed only if the catalog is empty
 *   npm run reset         -- wipe catalog tables and re-seed (user data is kept)
 *
 * User accounts and watchlists live in separate tables and are never touched.
 */

const fs = require('fs');
const path = require('path');
const { db, run, DB_PATH } = require('./db');

const DATA_FILE = path.join(__dirname, '..', 'data', 'heroverse.json');
const force = process.argv.includes('--force');

if (!fs.existsSync(DATA_FILE)) {
  console.error('Missing ' + DATA_FILE + '. Run `npm run extract` first.');
  process.exit(1);
}

const data = JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));

const existing = db.prepare('SELECT COUNT(*) AS n FROM media').get().n;
if (existing > 0 && !force) {
  console.log('Catalog already seeded (' + existing + ' media rows). Use `npm run reset` to rebuild.');
  process.exit(0);
}

if (force) {
  for (const table of ['episodes', 'media_cast', 'media', 'characters', 'teams', 'universes']) {
    db.exec('DELETE FROM ' + table);
  }
  console.log('Cleared catalog tables.');
}

/** node:sqlite only binds null/number/string/bigint/Buffer, so normalise first. */
function bind(value) {
  if (value === undefined || value === null) return null;
  if (typeof value === 'boolean') return value ? 1 : 0;
  if (Array.isArray(value) || typeof value === 'object') return JSON.stringify(value);
  return value;
}

function insert(table, columns, row) {
  // Only name columns the row actually has. Binding an absent field as NULL would
  // override the column's DEFAULT, and the API contract declares these fields
  // non-null — a stored NULL breaks strict clients when it is serialised back out.
  const present = columns.filter((c) => row[c] !== undefined && row[c] !== null);
  const placeholders = present.map(() => '?').join(', ');
  const sql = 'INSERT OR REPLACE INTO ' + table + ' (' + present.join(', ') + ') VALUES (' + placeholders + ')';
  run(sql, ...present.map((c) => bind(row[c])));
}

const UNIVERSE_COLS = ['id', 'name', 'code', 'tagLine', 'description', 'debutYear',
  'keyCharacterIds', 'totalMoviesCount', 'totalShowsCount', 'timelineType'];

const TEAM_COLS = ['id', 'name', 'universe', 'leader', 'headquarters', 'firstAppearance',
  'description', 'memberCharacterIds', 'keyMembers', 'featuredMediaIds', 'motto'];

const CHARACTER_COLS = ['id', 'name', 'realName', 'aliases', 'universe', 'alignment',
  'popularityScore', 'firstAppearance', 'biography', 'powers', 'powerLevel',
  'weaponsAndGear', 'affiliations', 'enemies', 'allies', 'comicOrigin',
  'featuredMediaIds', 'quote', 'accentColor', 'creators', 'equipment'];

const MEDIA_COLS = ['id', 'title', 'tagLine', 'overview', 'releaseYear', 'releaseDate',
  'rating', 'votesCount', 'durationMinutes', 'genres', 'type', 'universe',
  'characterIds', 'villainIds', 'teamIds', 'trailerTitle', 'trailerDuration',
  'trailerUrl', 'timelineYear', 'storyOrderNumber', 'releaseOrderNumber',
  'phaseOrEra', 'seasonsCount', 'episodesCount', 'isUpcoming', 'isTrending',
  'isFeaturedHero', 'posterColorSeed', 'director', 'studio', 'boxOffice',
  'ageRating', 'backdropKey'];

db.exec('BEGIN');
try {
  for (const u of data.universes) insert('universes', UNIVERSE_COLS, u);
  for (const t of data.teams) insert('teams', TEAM_COLS, t);
  for (const c of data.characters) insert('characters', CHARACTER_COLS, c);

  for (const m of data.mediaItems) {
    // The Kotlin source references a drawable resource; the API exposes it as a key.
    insert('media', MEDIA_COLS, { ...m, backdropKey: m.backdropResId || '' });

    (m.cast || []).forEach((member, ord) => {
      insert('media_cast', ['mediaId', 'ord', 'actorName', 'characterName', 'roleType'], {
        mediaId: m.id,
        ord,
        actorName: member.actorName,
        characterName: member.characterName,
        roleType: member.roleType || 'Main Cast',
      });
    });

    for (const ep of m.episodes || []) {
      insert('episodes', ['mediaId', 'seasonNumber', 'episodeNumber', 'title',
        'runtimeMinutes', 'airDate', 'rating', 'synopsis'], { ...ep, mediaId: m.id });
    }
  }
  db.exec('COMMIT');
} catch (err) {
  db.exec('ROLLBACK');
  throw err;
}

const counts = {
  universes: db.prepare('SELECT COUNT(*) AS n FROM universes').get().n,
  teams: db.prepare('SELECT COUNT(*) AS n FROM teams').get().n,
  characters: db.prepare('SELECT COUNT(*) AS n FROM characters').get().n,
  media: db.prepare('SELECT COUNT(*) AS n FROM media').get().n,
  cast: db.prepare('SELECT COUNT(*) AS n FROM media_cast').get().n,
  episodes: db.prepare('SELECT COUNT(*) AS n FROM episodes').get().n,
};

console.log('Seeded ' + DB_PATH);
for (const [k, v] of Object.entries(counts)) console.log('  ' + k + ': ' + v);

// Surface dangling cross-references so bad data is visible instead of silently 404ing.
const mediaIds = new Set(data.mediaItems.map((m) => m.id));
const charIds = new Set(data.characters.map((c) => c.id));
const dangling = [];
for (const m of data.mediaItems) {
  for (const id of [...(m.characterIds || []), ...(m.villainIds || [])]) {
    if (!charIds.has(id)) dangling.push('media ' + m.id + ' -> character ' + id);
  }
}
for (const c of data.characters) {
  for (const id of c.featuredMediaIds || []) {
    if (!mediaIds.has(id)) dangling.push('character ' + c.id + ' -> media ' + id);
  }
}
if (dangling.length) {
  console.log('\n' + dangling.length + ' dangling reference(s) in the source dataset '
    + '(the API omits these rather than failing):');
  for (const d of dangling.slice(0, 12)) console.log('  ' + d);
  if (dangling.length > 12) console.log('  ... and ' + (dangling.length - 12) + ' more');
}
