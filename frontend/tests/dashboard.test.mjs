import test from 'node:test';
import assert from 'node:assert/strict';
import axios from 'axios';
import { loadSource } from './load-source.mjs';

const values = new Map();
globalThis.sessionStorage = { getItem: key => values.get(key) ?? null, setItem: (key, value) => values.set(key, value), removeItem: key => values.delete(key) };
globalThis.localStorage = { getItem: () => null, setItem: () => {}, removeItem: () => {} };
let transport;
axios.defaults.adapter = config => transport(config);
const auth = await loadSource('lib/authSession.ts');
const {loadDashboard} = await loadSource('services/dashboardService.ts');
test.beforeEach(() => auth.writeAuthSession({ user: { id: 8, role: 'ROLE_SELLER' }, accessToken: 'access', refreshToken: 'refresh', rememberMe: false }));

test('dashboard sends only the selected period and session, with no client shop or role filter', async () => {
  transport = async config => {
    assert.equal(config.url, '/dashboard');
    assert.equal(config.headers.Authorization, 'Bearer access');
    assert.deepEqual(config.params, {days:30});
    return {config, status:200, headers:{}, data:{data:{orders:0}}};
  };
  assert.deepEqual(await loadDashboard(30, 999), {orders:0});
});

test('a failed dashboard request never substitutes sample sales', async () => {
  transport = async () => {throw new Error('offline');};
  await assert.rejects(loadDashboard(90), /offline/);
});
