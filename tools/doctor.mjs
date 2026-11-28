#!/usr/bin/env node
// Checks a live origin before you trust a release:
//
//   node tools/doctor.mjs --host drive.bansify.com --package com.bansify.drive \
//        --fingerprint 0D:B3:70:E9:...:3B:AF
//
// Verifies that /.well-known/assetlinks.json is served as JSON without a
// redirect, and that it lists this package with this certificate. Without both,
// Chrome shows the URL bar inside the app.

const FINGERPRINT = /^(?:[0-9A-F]{2}:){31}[0-9A-F]{2}$/;

function parseArgs(argv) {
  const out = {};
  for (let i = 0; i < argv.length; i += 2) {
    const key = argv[i];
    if (!key?.startsWith('--')) throw new Error(`unexpected argument: ${key}`);
    out[key.slice(2)] = argv[i + 1];
  }
  return out;
}

const args = parseArgs(process.argv.slice(2));
const host = (args.host || '').replace(/^https?:\/\//, '').replace(/\/$/, '');
const fingerprint = (args.fingerprint || '').toUpperCase();

if (!host || !args.package) {
  console.error('error: --host and --package are required');
  process.exit(1);
}
if (!FINGERPRINT.test(fingerprint)) {
  console.error('error: --fingerprint must be 32 colon-separated hex pairs');
  process.exit(1);
}

const url = `https://${host}/.well-known/assetlinks.json`;
const problems = [];

const response = await fetch(url, { redirect: 'manual' });
if (response.status !== 200) {
  problems.push(`${url} answered ${response.status} (must be 200, no redirect)`);
} else {
  const type = response.headers.get('content-type') || '';
  if (!type.includes('application/json')) {
    problems.push(`${url} is served as "${type}", not application/json`);
  }
  let statements = [];
  try {
    statements = await response.json();
  } catch {
    problems.push(`${url} is not valid JSON`);
  }
  const match = statements.find(
    (s) => s?.target?.package_name === args.package &&
      (s.target.sha256_cert_fingerprints || []).map((f) => f.toUpperCase()).includes(fingerprint)
  );
  if (!match) {
    problems.push(`no statement lists ${args.package} with ${fingerprint}`);
  }
}

if (problems.length) {
  for (const problem of problems) console.error(`✗ ${problem}`);
  process.exit(1);
}
console.log(`✓ ${host} publishes ${args.package} with ${fingerprint}`);
