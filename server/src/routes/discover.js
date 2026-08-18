'use strict';

/**
 * Discovery endpoints: search, trending, timeline, recommendations, stats and
 * achievements.
 *
 * These were previously computed on-device in HeroVerseRepository.kt. Running
 * them here means the ranking can be tuned without shipping a new APK.
 */

const express = require('express');
const repo = require('../repo');
const { all } = require('../db');
const { optionalAuth, requireAuth } = require('../auth');

const router = express.Router();

const MOVIE_TYPES = new Set(['MOVIE', 'ANIMATED_MOVIE']);

function watchItemsFor(userId) {
  if (!userId) return [];
  return all('SELECT * FROM watch_items WHERE userId = ?', userId);
}

// ---------------------------------------------------------------- search

router.get('/search', (req, res) => {
  const q = (req.query.q || '').trim();
  if (!q) return res.json({ query: '', media: [], characters: [], teams: [] });

  const media = repo.listMedia({ q, sort: 'rating' });
  const characters = repo.listCharacters({ q });
  const needle = q.toLowerCase();
  const teams = repo.listTeams().filter((t) => t.name.toLowerCase().includes(needle)
    || t.description.toLowerCase().includes(needle));

  return res.json({ query: q, media, characters, teams,
    totalCount: media.length + characters.length + teams.length });
});

// -------------------------------------------------------------- trending

router.get('/trending', (req, res) => {
  const limit = Number(req.query.limit) || 10;
  const flagged = repo.listMedia({ sort: 'rating' }).filter((m) => m.isTrending);
  const filler = repo.listMedia({ sort: 'rating' }).filter((m) => !m.isTrending);
  res.json({ items: [...flagged, ...filler].slice(0, limit) });
});

router.get('/upcoming', (_req, res) => {
  const items = repo.listMedia({ sort: 'release' }).filter((m) => m.isUpcoming);
  res.json({ items });
});

// -------------------------------------------------------------- timeline

router.get('/timeline', (req, res) => {
  const universe = req.query.universe || undefined;
  const order = req.query.order === 'release' ? 'release' : 'story';
  const items = repo.listMedia({ universe, sort: order === 'story' ? 'story' : 'release' });

  const nodes = items.map((item) => ({
    mediaId: item.id,
    title: item.title,
    releaseYear: item.releaseYear,
    storyYearText: item.timelineYear < 2000
      ? 'Year ' + item.timelineYear
      : item.timelineYear + ' A.D.',
    universe: item.universe,
    phase: item.phaseOrEra,
    type: item.type,
    rating: item.rating,
    durationOrSeasons: MOVIE_TYPES.has(item.type)
      ? item.durationMinutes + 'm'
      : item.seasonsCount + ' Season(s)',
    keyEventDescription: item.tagLine || (item.overview.slice(0, 80) + '...'),
  }));

  res.json({ order, universe: universe || null, items: nodes });
});

// ------------------------------------------------------- recommendations

/**
 * Scores unwatched titles by affinity with what the user already engaged with.
 * Anonymous callers get the highest-rated titles instead.
 */
function recommend(watchItems, limit) {
  const engagedIds = new Set(
    watchItems
      .filter((w) => w.watchStatus === 'WATCHED' || w.watchStatus === 'WATCHING' || w.isFavorite)
      .map((w) => w.mediaId),
  );

  const catalog = repo.listMedia({ sort: 'rating' });
  if (engagedIds.size === 0) {
    return { reason: 'top_rated', items: catalog.slice(0, limit) };
  }

  const engaged = catalog.filter((m) => engagedIds.has(m.id));
  const universeWeight = {};
  const genreWeight = {};
  for (const m of engaged) {
    universeWeight[m.universe] = (universeWeight[m.universe] || 0) + 1;
    for (const g of m.genres) genreWeight[g] = (genreWeight[g] || 0) + 1;
  }

  const ranked = catalog
    .filter((m) => !engagedIds.has(m.id))
    .map((m) => {
      let score = m.rating;
      score += (universeWeight[m.universe] || 0) * 1.5;
      score += m.genres.reduce((sum, g) => sum + (genreWeight[g] ? 0.8 : 0), 0);
      if (m.isTrending) score += 0.4;
      return { media: m, score };
    })
    .sort((a, b) => b.score - a.score)
    .slice(0, limit);

  return {
    reason: 'personalised',
    basedOn: engaged.map((m) => m.id),
    items: ranked.map((r) => ({ ...r.media, matchScore: Number(r.score.toFixed(2)) })),
  };
}

router.get('/recommendations', optionalAuth, (req, res) => {
  const limit = Number(req.query.limit) || 6;
  res.json(recommend(watchItemsFor(req.user && req.user.id), limit));
});

// ----------------------------------------------------------------- stats

router.get('/stats', requireAuth, (req, res) => {
  const items = watchItemsFor(req.user.id);
  let moviesWatched = 0;
  let showsWatched = 0;
  let minutes = 0;
  const universeCounts = {};

  for (const item of items) {
    if (item.watchStatus !== 'WATCHED') continue;
    const media = repo.getMedia(item.mediaId);
    if (!media) continue;
    if (MOVIE_TYPES.has(media.type)) {
      moviesWatched += 1;
      minutes += media.durationMinutes;
    } else {
      showsWatched += 1;
      minutes += media.episodesCount * 45;
    }
    universeCounts[media.universe] = (universeCounts[media.universe] || 0) + 1;
  }

  const favouriteUniverse = Object.entries(universeCounts)
    .sort((a, b) => b[1] - a[1])[0];

  res.json({
    moviesWatched,
    showsWatched,
    totalHoursWatched: Math.floor(minutes / 60),
    totalMinutesWatched: minutes,
    favoriteUniverse: favouriteUniverse ? favouriteUniverse[0] : 'MCU',
    completedWatchlistCount: moviesWatched + showsWatched,
    totalTrackedCount: items.filter((i) => i.watchStatus !== 'NONE' || i.isFavorite).length,
  });
});

// ---------------------------------------------------------- achievements

const ACHIEVEMENTS = [
  { id: 'marvel_explorer', title: 'Marvel Explorer', iconName: 'Shield', requiredCount: 3,
    description: 'Track 3 Marvel Cinematic Universe titles.',
    count: (ctx) => ctx.byUniverse('MCU') },
  { id: 'dc_explorer', title: 'DC Explorer', iconName: 'FlashOn', requiredCount: 3,
    description: 'Track or rate 3 DC Universe titles.',
    count: (ctx) => ctx.byUniverse('DCU') + ctx.byUniverse('ANIMATED_DC') },
  { id: 'animation_master', title: 'Animation Master', iconName: 'Movie', requiredCount: 2,
    description: 'Discover 2 superhero animated masterpieces.',
    count: (ctx) => ctx.byType('ANIMATED_MOVIE') + ctx.byType('ANIMATED_SERIES') },
  { id: 'veteran_watcher', title: 'Multiverse Veteran', iconName: 'Star', requiredCount: 5,
    description: 'Mark 5 movies or shows as watched.',
    count: (ctx) => ctx.watched },
  { id: 'critic', title: 'Resident Critic', iconName: 'RateReview', requiredCount: 4,
    description: 'Rate 4 titles you have finished.',
    count: (ctx) => ctx.rated },
  { id: 'collector', title: 'Vault Collector', iconName: 'Bookmark', requiredCount: 8,
    description: 'Keep 8 titles in your library.',
    count: (ctx) => ctx.tracked },
];

router.get('/achievements', requireAuth, (req, res) => {
  const items = watchItemsFor(req.user.id);
  const engaged = items.filter((i) => i.watchStatus !== 'NONE' || i.isFavorite);
  const mediaOf = (item) => repo.getMedia(item.mediaId);

  const ctx = {
    watched: items.filter((i) => i.watchStatus === 'WATCHED').length,
    rated: items.filter((i) => i.userRating > 0).length,
    tracked: engaged.length,
    byUniverse: (u) => engaged.filter((i) => { const m = mediaOf(i); return m && m.universe === u; }).length,
    byType: (t) => engaged.filter((i) => { const m = mediaOf(i); return m && m.type === t; }).length,
  };

  res.json({
    items: ACHIEVEMENTS.map((a) => {
      const currentCount = a.count(ctx);
      return {
        id: a.id,
        title: a.title,
        description: a.description,
        iconName: a.iconName,
        requiredCount: a.requiredCount,
        currentCount: Math.min(currentCount, a.requiredCount),
        isUnlocked: currentCount >= a.requiredCount,
      };
    }),
  });
});

module.exports = router;
