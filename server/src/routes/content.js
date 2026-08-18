'use strict';

/** Catalog endpoints: universes, teams, characters, media, and the bootstrap payload. */

const express = require('express');
const repo = require('../repo');

const router = express.Router();

function notFound(res, what) {
  return res.status(404).json({ error: 'not_found', message: what + ' not found.' });
}

// One call that fills an empty client cache. The Android app calls this on first
// launch and whenever its cached catalogVersion is stale.
router.get('/bootstrap', (_req, res) => {
  const media = repo.listMedia({ sort: 'release' });
  res.json({
    catalogVersion: require('../catalogVersion').current(),
    universes: repo.listUniverses(),
    teams: repo.listTeams(),
    characters: repo.listCharacters(),
    media: media.map(repo.withRelations),
  });
});

router.get('/universes', (_req, res) => {
  res.json({ items: repo.listUniverses() });
});

router.get('/universes/:id', (req, res) => {
  const universe = repo.getUniverse(req.params.id);
  if (!universe) return notFound(res, 'Universe');
  return res.json({
    ...universe,
    // Dangling ids in the source dataset are dropped rather than returned as nulls.
    keyCharacters: universe.keyCharacterIds
      .map(repo.getCharacter)
      .filter(Boolean),
    media: repo.listMedia({ universe: universe.code, sort: 'release' }),
    teams: repo.listTeams(universe.code),
  });
});

router.get('/teams', (req, res) => {
  res.json({ items: repo.listTeams(req.query.universe) });
});

router.get('/teams/:id', (req, res) => {
  const team = repo.getTeam(req.params.id);
  if (!team) return notFound(res, 'Team');
  return res.json({
    ...team,
    members: team.memberCharacterIds.map(repo.getCharacter).filter(Boolean),
    featuredMedia: team.featuredMediaIds.map(repo.getMedia).filter(Boolean),
  });
});

router.get('/characters', (req, res) => {
  const { universe, alignment, q } = req.query;
  res.json({ items: repo.listCharacters({ universe, alignment, q }) });
});

router.get('/characters/:id', (req, res) => {
  const character = repo.getCharacter(req.params.id);
  if (!character) return notFound(res, 'Character');
  return res.json({
    ...character,
    featuredMedia: character.featuredMediaIds.map(repo.getMedia).filter(Boolean),
  });
});

router.get('/media', (req, res) => {
  const { universe, type, genre, q, sort } = req.query;
  const limit = req.query.limit ? Number(req.query.limit) : undefined;
  res.json({ items: repo.listMedia({ universe, type, genre, q, sort, limit }) });
});

router.get('/media/:id', (req, res) => {
  const media = repo.getMediaWithRelations(req.params.id);
  if (!media) return notFound(res, 'Media');
  return res.json({
    ...media,
    characters: media.characterIds.map(repo.getCharacter).filter(Boolean),
    villains: media.villainIds.map(repo.getCharacter).filter(Boolean),
    teams: media.teamIds.map(repo.getTeam).filter(Boolean),
  });
});

module.exports = router;
