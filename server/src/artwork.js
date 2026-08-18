'use strict';

/**
 * Generated key art.
 *
 * The app ships no real poster images, and shipping licensed studio artwork is
 * not an option, so the server renders deterministic SVG key art from each
 * title's own palette and metadata. Every card gets a distinct, on-brand image
 * that the client loads over the network like any other poster.
 */

const express = require('express');
const repo = require('./repo');

const router = express.Router();

const UNIVERSE_ACCENT = {
  MCU: '#E62429',
  DCU: '#0476F2',
  SPIDER_VERSE: '#FF007F',
  X_MEN: '#F59E0B',
  ANIMATED_DC: '#38BDF8',
  ANIMATED_MARVEL: '#F43F5E',
  THE_BOYS: '#FF4500',
  INVINCIBLE: '#FFD700',
};

/** Kotlin stores colours as ARGB longs; drop alpha and emit CSS hex. */
function argbToHex(value) {
  const rgb = Number(value) & 0xFFFFFF;
  return '#' + rgb.toString(16).padStart(6, '0');
}

function mix(hex, target, amount) {
  const a = parseInt(hex.slice(1), 16);
  const b = parseInt(target.slice(1), 16);
  const out = [16, 8, 0].map((shift) => {
    const ca = (a >> shift) & 0xFF;
    const cb = (b >> shift) & 0xFF;
    return Math.round(ca + (cb - ca) * amount);
  });
  return '#' + out.map((c) => c.toString(16).padStart(2, '0')).join('');
}

function esc(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function defs(id, base, accent) {
  return [
    '<defs>',
    '<linearGradient id="bg' + id + '" x1="0" y1="0" x2="0.6" y2="1">',
    '<stop offset="0%" stop-color="' + mix(base, '#FFFFFF', 0.18) + '"/>',
    '<stop offset="45%" stop-color="' + base + '"/>',
    '<stop offset="100%" stop-color="' + mix(base, '#04060B', 0.86) + '"/>',
    '</linearGradient>',
    '<linearGradient id="scrim' + id + '" x1="0" y1="0.35" x2="0" y2="1">',
    '<stop offset="0%" stop-color="#04060B" stop-opacity="0"/>',
    '<stop offset="100%" stop-color="#04060B" stop-opacity="0.94"/>',
    '</linearGradient>',
    '<radialGradient id="glow' + id + '" cx="0.5" cy="0.32" r="0.62">',
    '<stop offset="0%" stop-color="' + accent + '" stop-opacity="0.55"/>',
    '<stop offset="100%" stop-color="' + accent + '" stop-opacity="0"/>',
    '</radialGradient>',
    '<pattern id="dots' + id + '" width="14" height="14" patternUnits="userSpaceOnUse">',
    '<circle cx="3" cy="3" r="1.4" fill="#FFFFFF" fill-opacity="0.10"/>',
    '</pattern>',
    '</defs>',
  ].join('');
}

/**
 * Card poster (2:3).
 *
 * Carries no title text: every surface that shows a poster also shows the title
 * as a label, and baking it into the art duplicated it on every card. The plate
 * supplies identity (universe colour, initial, rating) and lets the label lead.
 */
function posterSvg(media) {
  const base = argbToHex(media.posterColorSeed || 0xFF1E293B);
  const accent = UNIVERSE_ACCENT[media.universe] || '#22D3EE';
  const id = 'p';
  const W = 600;
  const H = 900;

  return [
    '<svg xmlns="http://www.w3.org/2000/svg" width="' + W + '" height="' + H + '" viewBox="0 0 ' + W + ' ' + H + '">',
    defs(id, base, accent),
    '<rect width="' + W + '" height="' + H + '" fill="url(#bg' + id + ')"/>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#glow' + id + ')"/>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#dots' + id + ')"/>',
    '<text x="' + (W / 2) + '" y="' + (H * 0.66) + '" text-anchor="middle" '
      + 'font-family="Arial Black, Helvetica, sans-serif" font-size="500" font-weight="900" '
      + 'fill="#FFFFFF" fill-opacity="0.16">' + esc(media.title.charAt(0).toUpperCase()) + '</text>',
    '<g opacity="0.55">',
    '<rect x="-60" y="' + (H * 0.72) + '" width="' + (W + 120) + '" height="6" fill="' + accent + '" transform="rotate(-8 300 ' + (H * 0.72) + ')"/>',
    '<rect x="-60" y="' + (H * 0.77) + '" width="' + (W + 120) + '" height="2" fill="' + accent + '" opacity="0.6" transform="rotate(-8 300 ' + (H * 0.77) + ')"/>',
    '</g>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#scrim' + id + ')"/>',
    // Bottom rule in the universe colour, echoing the card's own accent rule.
    '<rect x="0" y="' + (H - 10) + '" width="' + W + '" height="10" fill="' + accent + '"/>',
    '</svg>',
  ].join('');
}

/**
 * Featured hero art (3:4 portrait).
 *
 * The landscape backdrop cropped badly inside the tall pager card, so featured
 * placements get their own portrait composition.
 */
function heroSvg(media) {
  const base = argbToHex(media.posterColorSeed || 0xFF1E293B);
  const accent = UNIVERSE_ACCENT[media.universe] || '#22D3EE';
  const id = 'h';
  const W = 900;
  const H = 1200;

  return [
    '<svg xmlns="http://www.w3.org/2000/svg" width="' + W + '" height="' + H + '" viewBox="0 0 ' + W + ' ' + H + '">',
    defs(id, base, accent),
    '<rect width="' + W + '" height="' + H + '" fill="url(#bg' + id + ')"/>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#glow' + id + ')"/>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#dots' + id + ')"/>',
    // Concentric rings give the upper half structure, since the title overlay
    // occupies the lower third.
    '<g fill="none" stroke="#FFFFFF" stroke-opacity="0.10">',
    '<circle cx="' + (W / 2) + '" cy="' + (H * 0.34) + '" r="200" stroke-width="3"/>',
    '<circle cx="' + (W / 2) + '" cy="' + (H * 0.34) + '" r="290" stroke-width="2"/>',
    '<circle cx="' + (W / 2) + '" cy="' + (H * 0.34) + '" r="380" stroke-width="1"/>',
    '</g>',
    '<text x="' + (W / 2) + '" y="' + (H * 0.47) + '" text-anchor="middle" '
      + 'font-family="Arial Black, Helvetica, sans-serif" font-size="440" font-weight="900" '
      + 'fill="#FFFFFF" fill-opacity="0.20">' + esc(media.title.charAt(0).toUpperCase()) + '</text>',
    '<g opacity="0.5">',
    '<rect x="-80" y="' + (H * 0.56) + '" width="' + (W + 160) + '" height="7" fill="' + accent + '" transform="rotate(-6 450 ' + (H * 0.56) + ')"/>',
    '<rect x="-80" y="' + (H * 0.60) + '" width="' + (W + 160) + '" height="3" fill="' + accent + '" opacity="0.6" transform="rotate(-6 450 ' + (H * 0.60) + ')"/>',
    '</g>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#scrim' + id + ')"/>',
    '</svg>',
  ].join('');
}

function backdropSvg(media) {
  const base = argbToHex(media.posterColorSeed || 0xFF1E293B);
  const accent = UNIVERSE_ACCENT[media.universe] || '#22D3EE';
  const id = 'b';
  const W = 1280;
  const H = 720;

  return [
    '<svg xmlns="http://www.w3.org/2000/svg" width="' + W + '" height="' + H + '" viewBox="0 0 ' + W + ' ' + H + '">',
    defs(id, base, accent),
    '<rect width="' + W + '" height="' + H + '" fill="url(#bg' + id + ')"/>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#glow' + id + ')"/>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#dots' + id + ')"/>',
    '<text x="' + (W / 2) + '" y="' + (H * 0.78) + '" text-anchor="middle" '
      + 'font-family="Arial Black, Helvetica, sans-serif" font-size="520" font-weight="900" '
      + 'fill="#FFFFFF" fill-opacity="0.08">' + esc(media.title.charAt(0).toUpperCase()) + '</text>',
    '<g opacity="0.45">',
    '<rect x="-80" y="' + (H * 0.66) + '" width="' + (W + 160) + '" height="6" fill="' + accent + '" transform="rotate(-5 640 ' + (H * 0.66) + ')"/>',
    '</g>',
    '<rect width="' + W + '" height="' + H + '" fill="url(#scrim' + id + ')"/>',
    '</svg>',
  ].join('');
}

function characterSvg(character) {
  const base = argbToHex(character.accentColor || 0xFF22D3EE);
  const accent = mix(base, '#FFFFFF', 0.35);
  const id = 'c';
  const S = 600;
  const initials = character.name.split(/\s+/).map((w) => w.charAt(0)).join('').slice(0, 2).toUpperCase();

  return [
    '<svg xmlns="http://www.w3.org/2000/svg" width="' + S + '" height="' + S + '" viewBox="0 0 ' + S + ' ' + S + '">',
    defs(id, base, accent),
    '<rect width="' + S + '" height="' + S + '" fill="url(#bg' + id + ')"/>',
    '<rect width="' + S + '" height="' + S + '" fill="url(#glow' + id + ')"/>',
    '<rect width="' + S + '" height="' + S + '" fill="url(#dots' + id + ')"/>',
    '<circle cx="' + (S / 2) + '" cy="' + (S / 2) + '" r="' + (S * 0.34) + '" fill="none" '
      + 'stroke="#FFFFFF" stroke-opacity="0.22" stroke-width="3"/>',
    '<text x="' + (S / 2) + '" y="' + (S * 0.60) + '" text-anchor="middle" '
      + 'font-family="Arial Black, Helvetica, sans-serif" font-size="210" font-weight="900" '
      + 'letter-spacing="-6" fill="#FFFFFF" fill-opacity="0.94">' + esc(initials) + '</text>',
    '</svg>',
  ].join('');
}

function send(res, svg) {
  res.set('Content-Type', 'image/svg+xml; charset=utf-8');
  // Deterministic output, so let clients and CDNs cache hard.
  res.set('Cache-Control', 'public, max-age=31536000, immutable');
  res.send(svg);
}

router.get('/media/:id/poster.svg', (req, res) => {
  const media = repo.getMedia(req.params.id);
  if (!media) return res.status(404).json({ error: 'not_found' });
  return send(res, posterSvg(media));
});

router.get('/media/:id/hero.svg', (req, res) => {
  const media = repo.getMedia(req.params.id);
  if (!media) return res.status(404).json({ error: 'not_found' });
  return send(res, heroSvg(media));
});

router.get('/media/:id/backdrop.svg', (req, res) => {
  const media = repo.getMedia(req.params.id);
  if (!media) return res.status(404).json({ error: 'not_found' });
  return send(res, backdropSvg(media));
});

router.get('/characters/:id/portrait.svg', (req, res) => {
  const character = repo.getCharacter(req.params.id);
  if (!character) return res.status(404).json({ error: 'not_found' });
  return send(res, characterSvg(character));
});

module.exports = { router, UNIVERSE_ACCENT };
