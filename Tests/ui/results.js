// Capture du RESULTATS.md (texte brut, tel que généré par test-vN.sh) et du rapport JaCoCo réels.
// Usage : node results.js <dossier_resultats> <dossier_captures> <prefixe>
const puppeteer = require('puppeteer-core');
const fs = require('fs'); const path = require('path');
const [dir, out, v] = process.argv.slice(2);
const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
(async () => {
  const b = await puppeteer.launch({ executablePath: '/usr/bin/google-chrome', headless: true, args: ['--no-sandbox'], defaultViewport: { width: 1440, height: 900 } });
  const p = await b.newPage();
  const md = fs.readFileSync(path.join(dir, 'RESULTATS.md'), 'utf8');
  const jest = fs.readFileSync(path.join(dir, 'frontend-jest.log'), 'utf8').split('\n').filter((l) => /^(Tests|Test Suites):/.test(l)).join('\n');
  const mvn = fs.readFileSync(path.join(dir, 'backend-postgresql.log'), 'utf8').split('\n').filter((l) => /Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+$|BUILD/.test(l)).join('\n');
  const scen = fs.readFileSync(path.join(dir, 'scenarios.log'), 'utf8').trim().split('\n').slice(-1).join('\n');
  const html = `<html><body style="margin:0;background:#1e1e1e;color:#d4d4d4;font:15px/1.45 'DejaVu Sans Mono',monospace;padding:24px">
<div style="background:#264f78;color:#fff;padding:8px 12px;margin-bottom:16px">Rendu, sans modification, des fichiers produits par ./test-${v}.sh : ${esc(dir)}</div>
<div style="color:#6a9955">$ cat ${esc(path.relative(path.resolve(dir, '../..'), path.join(dir, 'RESULTATS.md')))}</div><pre style="white-space:pre-wrap">${esc(md)}</pre>
<div style="color:#6a9955">$ grep "Tests run\\|BUILD" backend-postgresql.log | tail -2</div><pre>${esc(mvn)}</pre>
<div style="color:#6a9955">$ grep "^Tests" frontend-jest.log</div><pre>${esc(jest)}</pre>
<div style="color:#6a9955">$ tail -1 scenarios.log</div><pre>${esc(scen)}</pre></body></html>`;
  await p.setContent(html);
  await p.screenshot({ path: path.join(out, `11_resultats_tests_${v}.png`), fullPage: true });
  await p.goto('file://' + path.resolve(dir, 'jacoco/index.html'), { waitUntil: 'load' });
  await p.screenshot({ path: path.join(out, `12_couverture_jacoco_${v}.png`), fullPage: true });
  await b.close(); console.log('ok');
})();
