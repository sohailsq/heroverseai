'use strict';

/** Catalog queries shared by the content, discovery and watchlist routes. */

const { all, get } = require('./db');

function listUniverses() {
  return all('SELECT * FROM universes ORDER BY debutYear ASC');
}

function getUniverse(id) {
  return get('SELECT * FROM universes WHERE id = ? OR code = ?', id, id);
}

function listTeams(universe) {
  return universe
    ? all('SELECT * FROM teams WHERE universe = ? ORDER BY name', universe)
    : all('SELECT * FROM teams ORDER BY name');
}

function getTeam(id) {
  return get('SELECT * FROM teams WHERE id = ?', id);
}

function listCharacters({ universe, alignment, q } = {}) {
  const where = [];
  const params = [];
  if (universe) { where.push('universe = ?'); params.push(universe); }
  if (alignment) { where.push('alignment = ?'); params.push(alignment); }
  if (q) {
    where.push('(name LIKE ? OR realName LIKE ? OR biography LIKE ? OR powers LIKE ?)');
    const like = '%' + q + '%';
    params.push(like, like, like, like);
  }
  const sql = 'SELECT * FROM characters'
    + (where.length ? ' WHERE ' + where.join(' AND ') : '')
    + ' ORDER BY popularityScore DESC, name ASC';
  return all(sql, ...params);
}

function getCharacter(id) {
  return get('SELECT * FROM characters WHERE id = ?', id);
}

function castFor(mediaId) {
  return all('SELECT actorName, characterName, roleType FROM media_cast WHERE mediaId = ? ORDER BY ord', mediaId);
}

function episodesFor(mediaId) {
  return all(
    'SELECT seasonNumber, episodeNumber, title, runtimeMinutes, airDate, rating, synopsis '
    + 'FROM episodes WHERE mediaId = ? ORDER BY seasonNumber, episodeNumber',
    mediaId,
  );
}

/** Attaches cast + episodes. Skipped for list endpoints to keep payloads small. */
function withRelations(media) {
  if (!media) return null;
  return { ...media, cast: castFor(media.id), episodes: episodesFor(media.id) };
}

const SORTS = {
  rating: 'rating DESC, releaseYear DESC',
  release: 'releaseYear DESC, releaseOrderNumber DESC',
  title: 'title ASC',
  story: 'timelineYear ASC, storyOrderNumber ASC',
};

function listMedia({ universe, type, genre, q, sort, limit } = {}) {
  const where = [];
  const params = [];
  if (universe) { where.push('universe = ?'); params.push(universe); }
  if (type) { where.push('type = ?'); params.push(type); }
  if (genre) { where.push('genres LIKE ?'); params.push('%"' + genre + '"%'); }
  if (q) {
    where.push('(title LIKE ? OR overview LIKE ? OR tagLine LIKE ? OR id IN '
      + '(SELECT mediaId FROM media_cast WHERE actorName LIKE ? OR characterName LIKE ?))');
    const like = '%' + q + '%';
    params.push(like, like, like, like, like);
  }
  let sql = 'SELECT * FROM media'
    + (where.length ? ' WHERE ' + where.join(' AND ') : '')
    + ' ORDER BY ' + (SORTS[sort] || SORTS.rating);
  if (limit) { sql += ' LIMIT ?'; params.push(limit); }
  return all(sql, ...params);
}

function getMedia(id) {
  return get('SELECT * FROM media WHERE id = ?', id);
}

function listAllMediaIds() {
  return all('SELECT id FROM media').map((r) => r.id);
}

module.exports = {
  listUniverses, getUniverse,
  listTeams, getTeam,
  listCharacters, getCharacter,
  listMedia, getMedia, getMediaWithRelations: (id) => withRelations(getMedia(id)),
  castFor, episodesFor, withRelations, listAllMediaIds,
};
