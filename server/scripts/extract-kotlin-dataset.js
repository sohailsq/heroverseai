#!/usr/bin/env node
/**
 * Converts app/src/main/java/com/example/data/dataset/HeroUniverseData.kt into
 * server/data/heroverse.json, which `npm run seed` loads into SQLite.
 *
 * The Kotlin file is a plain object of `listOf(Ctor(key = value, ...))` literals,
 * so a small recursive-descent reader over the constructor syntax is enough.
 * Re-run this whenever the bundled Kotlin dataset changes.
 */
const fs = require('fs');
const path = require('path');

const KT = path.join(__dirname, '..', '..', 'app', 'src', 'main', 'java',
  'com', 'example', 'data', 'dataset', 'HeroUniverseData.kt');
const OUT = path.join(__dirname, '..', 'data', 'heroverse.json');

const src = fs.readFileSync(KT, 'utf8');

let text = src;
let i = 0;

const BACKSLASH = String.fromCharCode(92);
const QUOTE = String.fromCharCode(34);

function ws() {
  while (i < text.length) {
    if (/\s/.test(text[i])) { i++; continue; }
    if (text[i] === '/' && text[i + 1] === '/') {
      while (i < text.length && text[i] !== '\n') i++;
      continue;
    }
    break;
  }
}

function readString() {
  i++; // opening quote
  let out = '';
  while (i < text.length && text[i] !== QUOTE) {
    if (text[i] === BACKSLASH) {
      const esc = text[i + 1];
      if (esc === 'n') out += '\n';
      else if (esc === 't') out += '\t';
      else if (esc === 'u') out += String.fromCharCode(parseInt(text.slice(i + 2, i + 6), 16));
      else out += esc;
      i += esc === 'u' ? 6 : 2;
      continue;
    }
    out += text[i++];
  }
  i++; // closing quote
  return out;
}

function readIdent() {
  const start = i;
  while (i < text.length && /[A-Za-z0-9_.]/.test(text[i])) i++;
  return text.slice(start, i);
}

// Positional arg names for constructors called without `key =`.
const POSITIONAL = {
  CastMember: ['actorName', 'characterName', 'roleType'],
  EpisodeItem: ['seasonNumber', 'episodeNumber', 'title', 'runtimeMinutes',
    'airDate', 'rating', 'synopsis'],
};

// Reads any value: string, number, boolean, listOf(...), Enum.MEMBER, Ctor(...), R.drawable.x
function readValue() {
  ws();
  const c = text[i];

  if (c === QUOTE) return readString();

  if (c === '-' || /[0-9]/.test(c)) {
    const start = i;
    if (c === '-') i++;
    if (text[i] === '0' && (text[i + 1] === 'x' || text[i + 1] === 'X')) {
      i += 2;
      while (i < text.length && /[0-9a-fA-F]/.test(text[i])) i++;
      if (text[i] === 'L') i++;
      const lit = text.slice(start, i).replace(/L$/, '');
      // Kotlin hex Long literals are ARGB colors here; keep them as plain numbers.
      return Number(BigInt(lit));
    }
    while (i < text.length && /[0-9.]/.test(text[i])) i++;
    const lit = text.slice(start, i);
    if (text[i] === 'f' || text[i] === 'F' || text[i] === 'L') i++;
    return Number(lit);
  }

  const ident = readIdent();
  if (ident === 'true') return true;
  if (ident === 'false') return false;
  if (ident === 'null') return null;

  ws();
  if (text[i] !== '(') {
    // Bare reference: enum member (UniverseType.MCU) or resource (R.drawable.img_x).
    const parts = ident.split('.');
    if (parts[0] === 'R') return { __drawable: parts[parts.length - 1] };
    return parts[parts.length - 1];
  }

  // Call expression.
  const short = ident.split('.').pop();
  i++; // consume '('
  if (short === 'listOf' || short === 'emptyList' || short === 'setOf') {
    const arr = [];
    ws();
    while (text[i] !== ')') {
      arr.push(readValue());
      ws();
      if (text[i] === ',') { i++; ws(); }
    }
    i++;
    return arr;
  }
  return { __type: short, ...readArgs(short) };
}

function readArgs(ctorName) {
  const obj = {};
  let positional = 0;
  ws();
  while (text[i] !== ')') {
    ws();
    const save = i;
    const key = readIdent();
    ws();
    if (key && text[i] === '=' && text[i + 1] !== '=') {
      i++;
      obj[key] = readValue();
    } else {
      i = save;
      const names = POSITIONAL[ctorName] || [];
      const name = names[positional] || ('arg' + positional);
      obj[name] = readValue();
      positional++;
    }
    ws();
    if (text[i] === ',') { i++; ws(); }
  }
  i++; // consume ')'
  return obj;
}

// Pulls `val <name>: List<...> = listOf( ... )` out of the object body.
function extractList(propName) {
  const re = new RegExp('val\\s+' + propName + '\\s*:\\s*List<[^>]+>\\s*=\\s*listOf\\s*\\(');
  const m = re.exec(src);
  if (!m) throw new Error('Could not find property "' + propName + '" in HeroUniverseData.kt');
  i = m.index + m[0].length;
  const arr = [];
  ws();
  while (text[i] !== ')') {
    arr.push(readValue());
    ws();
    if (text[i] === ',') { i++; ws(); }
  }
  return arr;
}

// Strip the __type marker the reader adds to nested constructors.
function clean(node) {
  if (Array.isArray(node)) return node.map(clean);
  if (node && typeof node === 'object') {
    if (node.__drawable) return node.__drawable;
    const out = {};
    for (const [k, v] of Object.entries(node)) {
      if (k === '__type') continue;
      out[k] = clean(v);
    }
    return out;
  }
  return node;
}

const data = clean({
  universes: extractList('universes'),
  teams: extractList('teams'),
  characters: extractList('characters'),
  mediaItems: extractList('mediaItems'),
});

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, JSON.stringify(data, null, 2));

console.log('Wrote ' + OUT);
for (const [k, v] of Object.entries(data)) console.log('  ' + k + ': ' + v.length);
