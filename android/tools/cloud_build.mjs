#!/usr/bin/env node
// Builds Studio 64 from the owner's ROM without a screen, then packs the game for the Android app.
// Runs from the root of a Studio 64 checkout (the GitHub workflow "Personal APK" clones
// supermochi64/studio64 and calls it):
//   ROM_DIR=../rom ANDROID_DIR=../android node ../android/tools/cloud_build.mjs
// It does what the setup page does: starts the server, sends the ROM (ROM_DIR/*.z64|.n64|.v64|.zip),
// starts the setup, waits until everything is built (engine, data, pictures, sample hacks), then
// downloads a playable game of the unmodified game and adds the sample hacks to it:
//   out/studio64-pack.zip   and   ANDROID_DIR/app/src/main/assets/bundled/pack.zip
// The pack contains Nintendo's code and assets (built from the ROM): it must stay private.
import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';

const ROOT = process.cwd();
const PORT = Number(process.env.PORT || 8064);
const BASE = `http://127.0.0.1:${PORT}`;
const say = (s) => console.log(`[cloud] ${s}`);
const die = (s) => { console.error(`\n::error::${s}\n`); process.exit(1); };
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

if (!fs.existsSync(path.join(ROOT, 'server', 'index.js'))) die('Run this from the root of the Studio 64 repository.');

// ---- the ROM -------------------------------------------------------------------------------
const romDir = path.resolve(process.env.ROM_DIR || path.join(ROOT, 'rom'));
const androidDir = path.resolve(process.env.ANDROID_DIR || path.join(ROOT, 'android'));
const roms = fs.existsSync(romDir) ? fs.readdirSync(romDir).filter((f) => /\.(z64|n64|v64|zip)$/i.test(f)) : [];
if (!roms.length) die(`No ROM in ${romDir}: put your Super Mario 64 (USA) ROM in the "rom" folder of your PRIVATE repository (.z64, .n64, .v64 or .zip).`);
const romFile = path.join(romDir, roms[0]);
say(`ROM: ${roms[0]} (${(fs.statSync(romFile).size / 1048576).toFixed(1)} MB)`);

// ---- the server ----------------------------------------------------------------------------
const server = spawn(process.execPath, ['server/index.js'], {
  cwd: ROOT, stdio: 'inherit',
  env: { ...process.env, PORT: String(PORT), HOST: '127.0.0.1', STUDIO_NO_BROWSER: '1' },
});
server.on('exit', (code) => say(`server process ended (${code}); the setup restarts it after the build`));

async function api(p, opts = {}) {
  const r = await fetch(BASE + p, opts);
  const type = r.headers.get('content-type') || '';
  const body = type.includes('json') ? await r.json() : Buffer.from(await r.arrayBuffer());
  if (!r.ok) throw new Error(`${p}: ${r.status} ${type.includes('json') ? JSON.stringify(body) : ''}`);
  return body;
}
async function waitUp(what, ms = 120000) {
  const end = Date.now() + ms;
  for (;;) {
    try { return await api(what); } catch (err) { if (Date.now() > end) throw err; }
    await sleep(1500);
  }
}

await waitUp('/api/setup/status');
say('server is up');

// ---- the setup -----------------------------------------------------------------------------
const up = await api(`/api/setup/rom?name=${encodeURIComponent(roms[0])}`, { method: 'POST', body: fs.readFileSync(romFile), headers: { 'content-type': 'application/octet-stream' } });
if (!up.ok) die(`The ROM was not accepted: ${up.title || ''} ${up.message || ''}\nStudio 64 needs Super Mario 64, USA version (SHA-1 9bef1128717f958171a4afac3ed78ee2bb4e86ce).`);
say(`ROM accepted: ${up.note || 'ok'}`);
await api('/api/setup/start', { method: 'POST', body: JSON.stringify({ sunshine: false }), headers: { 'content-type': 'application/json' } });
say('setup started (about 15-30 minutes)');

const deadline = Date.now() + 150 * 60 * 1000;
let last = '';
for (;;) {
  if (Date.now() > deadline) die('The setup took too long.');
  let st;
  try { st = await api('/api/setup/status'); } catch { await sleep(3000); continue; } // (restarting)
  const line = `${st.status}: ` + (st.steps || []).map((s) => `${s.id}=${s.state}${s.progress != null && s.state === 'running' ? ` ${Math.round(s.progress * 100)}%` : ''}`).join(' ');
  if (line !== last) { say(line); last = line; }
  if (st.status === 'failed') {
    let log = '';
    try { log = String(await api('/api/setup/log')).slice(-6000); } catch { /* no log */ }
    console.log(log);
    die(`The setup failed: ${st.error?.title || ''} ${st.error?.message || ''}`);
  }
  const essential = (st.steps || []).filter((s) => !s.soft);
  const soft = (st.steps || []).filter((s) => s.soft);
  const allDone = essential.every((s) => s.state === 'done' || s.state === 'skipped')
    && soft.every((s) => ['done', 'skipped', 'failed', 'warning'].includes(s.state));
  if (st.status === 'done' && allDone) break;
  await sleep(10000);
}
say('setup finished');

// the server restarts after the setup (it loads the new object catalog)
await sleep(3000);
await waitUp('/api/catalog', 180000);

// ---- the pack ------------------------------------------------------------------------------
const { zipRead, zipWrite } = await import(path.join(ROOT, 'server', 'zip.js'));
const created = await api('/api/hub/create', {
  method: 'POST', headers: { 'content-type': 'application/json' },
  body: JSON.stringify({ name: 'Super Mario 64', level: 16, description: 'The original game, unmodified.' }),
});
say(`project ${created.id}: downloading the playable game`);
const playable = await api(`/api/projects/${created.id}/standalone.zip`);
const entries = [];
for (const [name, data] of zipRead(playable)) entries.push({ name, data, store: /\.(wasm|png|jpe?g|webp|mp3|ogg)$/i.test(name) });
const samplesDir = path.join(ROOT, 'server', 'samples');
const samples = fs.existsSync(samplesDir) ? fs.readdirSync(samplesDir).filter((f) => f.endsWith('.s64hack')) : [];
for (const f of samples) entries.push({ name: `s64hacks/${f}`, data: fs.readFileSync(path.join(samplesDir, f)), store: true });
say(`sample hacks: ${samples.join(', ') || 'none'}`);
const pack = zipWrite(entries);

fs.mkdirSync(path.join(ROOT, 'out'), { recursive: true });
fs.writeFileSync(path.join(ROOT, 'out', 'studio64-pack.zip'), pack);
const bundled = path.join(androidDir, 'app', 'src', 'main', 'assets', 'bundled');
fs.mkdirSync(bundled, { recursive: true });
fs.writeFileSync(path.join(bundled, 'pack.zip'), pack);
say(`pack: ${(pack.length / 1048576).toFixed(1)} MB`);

try { server.kill(); } catch { /* gone */ }
process.exit(0);
