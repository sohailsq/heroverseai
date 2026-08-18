'use strict';

/** Account endpoints: register, login, and the current-user probe. */

const express = require('express');
const bcrypt = require('bcryptjs');
const crypto = require('crypto');
const { get, run } = require('../db');
const { signToken, requireAuth } = require('../auth');

const router = express.Router();

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const MIN_PASSWORD_LENGTH = 8;

function publicUser(user) {
  return { id: user.id, email: user.email, displayName: user.displayName, createdAt: user.createdAt };
}

function validate(email, password) {
  if (!email || !EMAIL_RE.test(email)) {
    return { error: 'invalid_email', message: 'Enter a valid email address.' };
  }
  if (!password || password.length < MIN_PASSWORD_LENGTH) {
    return {
      error: 'weak_password',
      message: 'Password must be at least ' + MIN_PASSWORD_LENGTH + ' characters.',
    };
  }
  return null;
}

router.post('/register', (req, res) => {
  const email = String(req.body.email || '').trim().toLowerCase();
  const password = String(req.body.password || '');
  const displayName = String(req.body.displayName || '').trim() || email.split('@')[0];

  const invalid = validate(email, password);
  if (invalid) return res.status(400).json(invalid);

  if (get('SELECT id FROM users WHERE email = ?', email)) {
    return res.status(409).json({ error: 'email_taken', message: 'That email is already registered.' });
  }

  const user = {
    id: crypto.randomUUID(),
    email,
    displayName,
    passwordHash: bcrypt.hashSync(password, 10),
    createdAt: Date.now(),
  };

  run('INSERT INTO users (id, email, displayName, passwordHash, createdAt) VALUES (?, ?, ?, ?, ?)',
    user.id, user.email, user.displayName, user.passwordHash, user.createdAt);

  return res.status(201).json({ token: signToken(user), user: publicUser(user) });
});

router.post('/login', (req, res) => {
  const email = String(req.body.email || '').trim().toLowerCase();
  const password = String(req.body.password || '');

  const user = get('SELECT * FROM users WHERE email = ?', email);
  // Same response for unknown email and wrong password, so the endpoint does not
  // reveal which addresses are registered.
  if (!user || !bcrypt.compareSync(password, user.passwordHash)) {
    return res.status(401).json({ error: 'invalid_credentials', message: 'Incorrect email or password.' });
  }

  return res.json({ token: signToken(user), user: publicUser(user) });
});

router.get('/me', requireAuth, (req, res) => {
  const user = get('SELECT * FROM users WHERE id = ?', req.user.id);
  if (!user) return res.status(404).json({ error: 'not_found', message: 'Account no longer exists.' });
  return res.json({ user: publicUser(user) });
});

module.exports = router;
