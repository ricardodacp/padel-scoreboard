const assert = require('node:assert/strict');
const { webcrypto } = require('node:crypto');
const fs = require('node:fs');
const vm = require('node:vm');

const html = fs.readFileSync('app/src/main/assets/index.html', 'utf8');
const configuration = html.slice(html.indexOf('let DEVS='), html.indexOf('// Display name for each button.'));
const dispatch = html.slice(html.indexOf('window.padelNet='), html.indexOf("$('watch').addEventListener"));
const settings = [
  { type: 'apple', hw: 'net:a1', name: 'Watch', token: '01'.repeat(16), team: 1, map: { ponto: 'me' } },
  { type: 'apple', hw: 'net:a3', name: 'Tablet', team: 0, map: { ponto: 'me' } },
  { type: 'bip', hw: 'bip:w0', name: 'Band', team: 0, map: { 1: 'me' } },
  { type: 'pad', hw: 'pad:gamepad', name: 'Gamepad', team: 0, map: { A: 'me' } },
];
let saved = JSON.stringify(settings);
let granted;
let previousListener;
let nativeStore = '{}';
let watchActions;
let signals = [];

function openApp() {
  const Android = {
    net(on) { previousListener = on; },
    loadRemoteKeys() { return nativeStore; },
    saveRemoteKeys(keys) { nativeStore = keys; return true; },
    watchRemotes(keys) { watchActions = keys.split(','); },
    wifiRemotes(keys) { granted = keys.split(','); },
  };
  return vm.createContext({
    DK: 'devices',
    window: { Android },
    crypto: webcrypto,
    padKey: signal => { signals.push(signal); return true; },
    watchText: () => ['Test team 15–0', 'Games 0–0'],
    T: text => text,
    localStorage: { getItem: () => saved, setItem: (_, value) => { saved = value; } },
  });
}

let state = openApp();
vm.runInContext(configuration, state);
vm.runInContext(dispatch, state);
assert.notEqual(granted, undefined, 'legacy devices must register credentials with the HTTP server');
assert.notEqual(previousListener, true, 'the unauthenticated listener must never be enabled');
assert.match(granted[0], /^[a-f0-9]{32}$/);
assert.match(granted[2], /^[a-f0-9]{32}$/);
assert.notEqual(granted[0], granted[2], 'each device needs a separate credential');
assert.equal(granted[1], '');
assert.equal(granted[3], '');
const [watchKey, , tabletKey] = granted;
assert.match(watchActions?.[0] || '', /^[a-f0-9]{32}$/, 'each existing Gadgetbridge pairing must have a private code');
assert.notEqual(watchKey, settings[0].token, 'a code from an older backup must be rotated');
assert.equal(JSON.parse(saved)[0].token, undefined, 'backup-eligible settings must not contain credentials');
assert.equal(JSON.parse(nativeStore)['net:a1'], watchKey);
assert.equal(JSON.parse(saved)[0].team, 1, 'migration must preserve team assignment');
assert.deepEqual(JSON.parse(saved)[3], settings[3], 'Bluetooth devices must be preserved');

state = openApp();
vm.runInContext(configuration, state);
vm.runInContext(dispatch, state);
assert.equal(granted[0], watchKey, 'a saved pairing must survive restarting the app');
assert.equal(granted[2], tabletKey);
assert.equal(state.window.padelWatch('0', 'ab'.repeat(16), 1), false);
assert.equal(state.window.padelWatch('0', watchActions[0], 1), true);
assert.deepEqual(signals, ['bip|w0|1']);
signals = [];
assert.match(state.window.padelNet('1', watchKey, 'ponto'), /Test team/);
assert.deepEqual(signals, ['net|a1|ponto']);
vm.runInContext("DEVS = DEVS.filter(device => device.hw !== 'net:a1'); saveDevs()", state);
assert.equal(granted[0], '', 'removing a device must revoke its credential');
assert.equal(granted[2], tabletKey, 'removing a device must preserve other pairings');
assert.equal(state.window.padelNet('1', watchKey, 'ponto'), null, 'a revoked request in flight must fail');
assert.deepEqual(signals, ['net|a1|ponto'], 'revoked requests must not reach scoring');

vm.runInContext("WZ = {type:'apple', hw:'net:a1', token:newRemoteToken()}; devSys()", state);
assert.match(granted[0], /^[a-f0-9]{32}$/);
assert.notEqual(granted[0], watchKey, 'reusing a slot must never reuse the previous credential');
assert.doesNotMatch(state.window.padelNet('1', granted[0], 'resultado'), /Test team/,
  'an unsaved pairing must not reveal the match score');
vm.runInContext("WZ=null; devSys()", state);
assert.equal(granted[0], '', 'cancelling setup must revoke the temporary credential');
console.log('Wi-Fi pairing, legacy settings migration, persistence and revocation passed.');
