'use strict';

/**
 * Watchlist endpoints.
 *
 * The phone stays the source of truth while offline; `POST /sync` reconciles the
 * two sides with last-write-wins on `updatedAt`, then returns the merged set so
 * the client can overwrite its Room table in one transaction.
 */

const express = require('express');
const { all, get, run, db } = require('../db');
const repo = require('../repo');
const { requireAuth } = require('../auth');

const router = express.Router();
router.use(requireAuth);

const VALID_STATUS = new Set(['NONE', 'PLAN_TO_WATCH', 'WANT_TO_WATCH', 'WATCHING', 'WATCHED']);

function rowsFor(userId) {
  return all('SELECT mediaId, watchStatus, isFavorite, userRating, progressPercent, '
    + 'userNotes, updatedAt FROM watch_items WHERE userId = ? ORDER BY updatedAt DESC', userId);
}

function normalise(input) {
  const status = String(input.watchStatus || 'NONE').toUpperCase();
  return {
    watchStatus: VALID_STATUS.has(status) ? status : 'NONE',
    isFavorite: input.isFavorite ? 1 : 0,
    userRating: Math.max(0, Math.min(10, Number(input.userRating) || 0)),
    progressPercent: Math.max(0, Math.min(100, Math.trunc(Number(input.progressPercent) || 0))),
    userNotes: String(input.userNotes || '').slice(0, 2000),
    updatedAt: Number(input.updatedAt) || Date.now(),
  };
}

function upsert(userId, mediaId, item) {
  run('INSERT INTO watch_items (userId, mediaId, watchStatus, isFavorite, userRating, '
    + 'progressPercent, userNotes, updatedAt) VALUES (?, ?, ?, ?, ?, ?, ?, ?) '
    + 'ON CONFLICT(userId, mediaId) DO UPDATE SET watchStatus = excluded.watchStatus, '
    + 'isFavorite = excluded.isFavorite, userRating = excluded.userRating, '
    + 'progressPercent = excluded.progressPercent, userNotes = excluded.userNotes, '
    + 'updatedAt = excluded.updatedAt',
    userId, mediaId, item.watchStatus, item.isFavorite, item.userRating,
    item.progressPercent, item.userNotes, item.updatedAt);
}

router.get('/', (req, res) => {
  const items = rowsFor(req.user.id);
  const expand = req.query.expand === 'media';
  res.json({
    items: expand
      ? items.map((i) => ({ ...i, media: repo.getMedia(i.mediaId) })).filter((i) => i.media)
      : items,
  });
});

router.put('/:mediaId', (req, res) => {
  const { mediaId } = req.params;
  if (!repo.getMedia(mediaId)) {
    return res.status(404).json({ error: 'not_found', message: 'Unknown media id.' });
  }
  const item = normalise(req.body || {});
  upsert(req.user.id, mediaId, item);
  return res.json({ item: { mediaId, ...item, isFavorite: Boolean(item.isFavorite) } });
});

router.delete('/:mediaId', (req, res) => {
  const result = run('DELETE FROM watch_items WHERE userId = ? AND mediaId = ?',
    req.user.id, req.params.mediaId);
  return res.json({ deleted: result.changes > 0 });
});

/**
 * Body: { items: [{ mediaId, watchStatus, isFavorite, userRating, progressPercent,
 *                   userNotes, updatedAt }] }
 * Returns the merged server state.
 */
router.post('/sync', (req, res) => {
  const incoming = Array.isArray(req.body && req.body.items) ? req.body.items : [];
  if (incoming.length > 5000) {
    return res.status(413).json({ error: 'too_many_items', message: 'Sync batch too large.' });
  }

  const userId = req.user.id;
  const known = new Set(repo.listAllMediaIds());
  let applied = 0;
  let skipped = 0;

  db.exec('BEGIN');
  try {
    for (const raw of incoming) {
      const mediaId = String(raw.mediaId || '');
      if (!mediaId || !known.has(mediaId)) { skipped += 1; continue; }

      const item = normalise(raw);
      const existing = get('SELECT updatedAt FROM watch_items WHERE userId = ? AND mediaId = ?',
        userId, mediaId);

      // Last write wins. Ties keep the server copy so repeat syncs are idempotent.
      if (existing && existing.updatedAt >= item.updatedAt) { skipped += 1; continue; }

      upsert(userId, mediaId, item);
      applied += 1;
    }
    db.exec('COMMIT');
  } catch (err) {
    db.exec('ROLLBACK');
    throw err;
  }

  return res.json({ applied, skipped, syncedAt: Date.now(), items: rowsFor(userId) });
});

module.exports = router;
