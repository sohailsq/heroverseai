'use strict';

const express = require('express');
const cors = require('cors');
const morgan = require('morgan');
const os = require('os');

const { db } = require('./db');
const catalogVersion = require('./catalogVersion');
const contentRoutes = require('./routes/content');
const discoverRoutes = require('./routes/discover');
const authRoutes = require('./routes/authRoutes');
const watchlistRoutes = require('./routes/watchlist');
const { router: artworkRoutes } = require('./artwork');

const PORT = Number(process.env.PORT) || 4000;
// 0.0.0.0 so a phone on the same Wi-Fi can reach the dev server.
const HOST = process.env.HOST || '0.0.0.0';

const app = express();
app.disable('x-powered-by');
app.set('trust proxy', true);

app.use(cors());
app.use(express.json({ limit: '1mb' }));
app.use(morgan(process.env.NODE_ENV === 'production' ? 'combined' : 'dev'));

/**
 * Injects artwork URLs into every response.
 *
 * Doing it here (rather than storing URLs in the database) keeps the rows
 * host-agnostic: the same database works on localhost, on a LAN IP, and behind
 * a deployed domain without a re-seed.
 */
app.use((req, res, next) => {
  const origin = process.env.PUBLIC_BASE_URL || (req.protocol + '://' + req.get('host'));

  function decorate(node) {
    if (Array.isArray(node)) return node.map(decorate);
    if (!node || typeof node !== 'object') return node;

    const out = {};
    for (const [key, value] of Object.entries(node)) out[key] = decorate(value);

    if (typeof out.id === 'string') {
      if (out.type && out.universe && out.title) {
        out.posterUrl = origin + '/artwork/media/' + out.id + '/poster.svg';
        out.backdropUrl = origin + '/artwork/media/' + out.id + '/backdrop.svg';
        out.heroUrl = origin + '/artwork/media/' + out.id + '/hero.svg';
      } else if (out.alignment && out.name) {
        out.portraitUrl = origin + '/artwork/characters/' + out.id + '/portrait.svg';
      }
    }
    return out;
  }

  const originalJson = res.json.bind(res);
  res.json = (body) => originalJson(decorate(body));
  next();
});

app.get('/health', (_req, res) => {
  const counts = db.prepare(
    'SELECT (SELECT COUNT(*) FROM media) AS media, (SELECT COUNT(*) FROM characters) AS characters, '
    + '(SELECT COUNT(*) FROM users) AS users',
  ).get();
  res.json({
    status: 'ok',
    uptimeSeconds: Math.round(process.uptime()),
    catalogVersion: catalogVersion.current(),
    counts,
  });
});

app.use('/api/v1/auth', authRoutes);
app.use('/api/v1/watchlist', watchlistRoutes);
app.use('/api/v1', contentRoutes);
app.use('/api/v1', discoverRoutes);
app.use('/artwork', artworkRoutes);

app.use((req, res) => {
  res.status(404).json({ error: 'not_found', message: 'No route for ' + req.method + ' ' + req.path });
});

app.use((err, _req, res, _next) => {
  console.error('[error]', err);
  res.status(err.status || 500).json({
    error: 'server_error',
    message: process.env.NODE_ENV === 'production' ? 'Something went wrong.' : String(err.message || err),
  });
});

function lanAddresses() {
  return Object.values(os.networkInterfaces())
    .flat()
    .filter((iface) => iface && iface.family === 'IPv4' && !iface.internal)
    .map((iface) => iface.address);
}

if (require.main === module) {
  app.listen(PORT, HOST, () => {
    console.log('\n  HeroVerse API listening on port ' + PORT);
    console.log('  Catalog version: ' + catalogVersion.current());
    console.log('\n  Emulator:  http://10.0.2.2:' + PORT + '/api/v1');
    for (const address of lanAddresses()) {
      console.log('  Phone:     http://' + address + ':' + PORT + '/api/v1');
    }
    console.log('  This PC:   http://localhost:' + PORT + '/health\n');
  });
}

module.exports = app;
