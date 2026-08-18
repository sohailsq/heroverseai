'use strict';

/**
 * A fingerprint of the catalog contents.
 *
 * The Android client stores this alongside its Room cache and only re-downloads
 * the catalog when the value changes, so a normal launch costs one cheap request.
 */

const crypto = require('crypto');
const { db } = require('./db');

let cached = null;

function compute() {
  const rows = db.prepare(
    'SELECT id FROM media UNION ALL SELECT id FROM characters '
    + 'UNION ALL SELECT id FROM teams UNION ALL SELECT id FROM universes ORDER BY id',
  ).all();
  const counts = db.prepare(
    'SELECT (SELECT COUNT(*) FROM media_cast) AS c, (SELECT COUNT(*) FROM episodes) AS e',
  ).get();
  const payload = rows.map((r) => r.id).join('|') + '#' + counts.c + '#' + counts.e;
  return crypto.createHash('sha1').update(payload).digest('hex').slice(0, 16);
}

function current() {
  if (!cached) cached = compute();
  return cached;
}

/** Call after any write to the catalog tables. */
function invalidate() {
  cached = null;
}

module.exports = { current, invalidate };
