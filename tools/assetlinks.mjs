#!/usr/bin/env node
// Generates the /.well-known/assetlinks.json an origin must publish so Chrome
// hides the URL bar for the wrapper app.
//
//   node tools/assetlinks.mjs --package com.bansify.drive \
//        --fingerprint 0D:B3:70:E9:...:3B:AF \
//        [--out public/.well-known/assetlinks.json] [--extra com.other.app]
//
// Without --out it prints the JSON, so it can be piped or reviewed first.

import { writeFileSync, mkdirSync } from 'node:fs';
import { dirname } from 'node:path';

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
const packages = [args.package, ...(args.extra ? args.extra.split(',') : [])].filter(Boolean);
const fingerprint = (args.fingerprint || '').toUpperCase();

if (!packages.length) {
  console.error('error: --package is required');
  process.exit(1);
}
if (!FINGERPRINT.test(fingerprint)) {
  console.error('error: --fingerprint must be 32 colon-separated hex pairs, e.g. 0D:B3:...:AF');
  process.exit(1);
}

const statements = packages.map((name) => ({
  relation: ['delegate_permission/common.handle_all_urls'],
  target: {
    namespace: 'android_app',
    package_name: name,
    sha256_cert_fingerprints: [fingerprint],
  },
}));

const json = `${JSON.stringify(statements, null, 2)}\n`;

if (args.out) {
  mkdirSync(dirname(args.out), { recursive: true });
  writeFileSync(args.out, json);
  console.log(`wrote ${args.out} for ${packages.join(', ')}`);
} else {
  process.stdout.write(json);
}
