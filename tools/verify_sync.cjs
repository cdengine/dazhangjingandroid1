/* web 版 → Android 同步后的校验脚本(Node 运行,不进 APK)。
   1) JS 里 getElementById 引用的所有元素 ID 必须存在于 index.html;
   2) 用最小浏览器 shim 跑 android_patch.js 的冒烟检查(等价于 tests/android-smoke.html)。
   用法:node tools/verify_sync.cjs */
const fs = require('fs');
const path = require('path');
const root = path.resolve(__dirname, '..', 'app', 'src', 'main', 'assets', 'app');
const html = fs.readFileSync(path.join(root, 'index.html'), 'utf8');
const jsDir = path.join(root, 'js');
const files = fs.readdirSync(jsDir).filter(f => f.endsWith('.js'));
const allJs = files.map(f => fs.readFileSync(path.join(jsDir, f), 'utf8')).join('\n');
const idRe = /getElementById\(\s*["']([\w-]+)["']/g;
const ids = new Set();
let m;
while ((m = idRe.exec(allJs))) ids.add(m[1]);
const missing = [...ids].filter(id => !html.includes('id="' + id + '"'));
console.log('IDs referenced by JS:', ids.size);
console.log('missing in index.html:', missing.length ? missing.join(', ') : '(none)');

/* ── 模拟 android-smoke.html 的检查项 ── */
const store = {};
const localStorage = {
  getItem: k => (k in store ? store[k] : null),
  setItem: (k, v) => { store[k] = String(v); },
  removeItem: k => { delete store[k]; },
  clear: () => { for (const k in store) delete store[k]; },
};
function elStub() {
  const base = { style: {}, classList: { toggle(){}, add(){}, remove(){} }, addEventListener(){}, appendChild(){}, setAttribute(){}, getAttribute: () => null, hidden: false, value: '', textContent: '', innerHTML: '' };
  return new Proxy(base, {
    get(t, p) { return t[p]; },
    set(t, p, v) { t[p] = v; return true; },
  });
}
const hashListeners = [];
const document = {
  getElementById: () => elStub(),
  createElement: () => elStub(),
  documentElement: elStub(),
  body: elStub(),
  addEventListener(ev, fn) { if (ev === 'hashchange') hashListeners.push(fn); },
  querySelector: () => elStub(),
  querySelectorAll: () => [],
};
const location = { hash: '' };
const window = {
  addEventListener(){},
  innerWidth: 800,
  getSelection: () => null,
  location,
  dispatchHash() { hashListeners.forEach(f => f()); },
};
global.window = window;
global.document = document;
global.localStorage = localStorage;
global.location = location;
global.navigator = { userAgent: 'node' };
global.fetch = async () => { throw new Error('offline'); };
global.HTMLElement = function () {};
global.XMLHttpRequest = function () {};
global.Image = function () {};

const code = ['sync.js', 'storage.js', 'android_patch.js']
  .map(f => fs.readFileSync(path.join(jsDir, f), 'utf8'))
  .join('\n;\n') + '\n;globalThis.Store = Store; globalThis.Sync = Sync;';
(0, eval)(code);

const out = [];
const check = (n, c, d) => out.push((c ? 'PASS ' : 'FAIL ') + n + (d ? '  ' + d : ''));
check('android_patch.js loaded', typeof window.appBack === 'function');
const s = Store.getSettings();
check('default sync=false', s.sync === false, 'sync=' + s.sync);
localStorage.removeItem('cbeta.syncUrl');
check('unset Sync.URL=""', Sync.URL === '', 'URL=' + JSON.stringify(Sync.URL));
localStorage.setItem('cbeta.syncUrl', 'http://192.168.1.5:8000/api/sync');
check('configured Sync.URL ok', Sync.URL === 'http://192.168.1.5:8000/api/sync', 'URL=' + Sync.URL);
localStorage.removeItem('cbeta.syncUrl');
let exitCalled = false;
window.AndroidBridge = { exit: () => { exitCalled = true; } };
const handled = window.appBack();
check('appBack returns boolean', typeof handled === 'boolean', 'handled=' + handled);
check('home state returns false', handled === false, 'handled=' + handled);
check('home state calls AndroidBridge.exit', exitCalled === true, 'exitCalled=' + exitCalled);

console.log(out.join('\n'));
const failed = out.some(l => l.startsWith('FAIL')) || missing.length > 0;
console.log(failed ? 'RESULT: FAIL' : 'RESULT: ALL PASS');
process.exit(failed ? 1 : 0);
