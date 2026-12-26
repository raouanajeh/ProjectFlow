// Captures des rapports d'analyse statique réellement générés (quality-vN.sh) d'une version.
// Usage : node analyse.js <dossier_Analyse_Statique> <dossier_captures> <v1|v2>
const puppeteer = require('puppeteer-core');
const fs = require('fs'); const path = require('path');
const [dir, out, v] = process.argv.slice(2);
const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
const text = (title, file, body) => `<html><body style="margin:0;background:#1e1e1e;color:#d4d4d4;font:13px/1.4 'DejaVu Sans Mono',monospace;padding:20px">
<div style="background:#264f78;color:#fff;padding:8px 12px;margin-bottom:12px">${esc(title)} — contenu non modifié de ${esc(file)}</div><pre>${esc(body)}</pre></body></html>`;
(async () => {
  const b = await puppeteer.launch({ executablePath: '/usr/bin/google-chrome', headless: true, args: ['--no-sandbox'], defaultViewport: { width: 1440, height: 900 } });
  const p = await b.newPage();
  const html = async (f, name, full = false) => { await p.goto('file://' + path.resolve(dir, f), { waitUntil: 'load' }); await p.screenshot({ path: path.join(out, name), fullPage: full }); };
  await html('backend/pmd.html', `13_pmd_${v}.png`);
  await html('backend/cpd.html', `14_cpd_duplication_${v}.png`);
  const liz = fs.readFileSync(path.join(dir, 'backend/lizard.txt'), 'utf8');
  const tail = liz.split('\n').filter((l) => l.trim()).slice(-25).join('\n');
  await p.setContent(text(`lizard ${v.toUpperCase()} (fin du rapport : synthèse et méthodes au-delà des seuils)`, `Analyse_Statique/backend/lizard.txt`, tail));
  await p.screenshot({ path: path.join(out, `15_lizard_${v}.png`), fullPage: true });
  const s = JSON.parse(fs.readFileSync(path.join(dir, 'summary.json'), 'utf8'));
  await p.setContent(text(`Synthèse des métriques ${v.toUpperCase()}`, 'Analyse_Statique/summary.json', JSON.stringify(s, null, 2)));
  await p.screenshot({ path: path.join(out, `16_synthese_metriques_${v}.png`), fullPage: true });
  const es = fs.readFileSync(path.join(dir, 'frontend/eslint.txt'), 'utf8').trim() || '(aucune sortie : 0 erreur, 0 avertissement)';
  await p.setContent(text(`ESLint frontend ${v.toUpperCase()}`, 'Analyse_Statique/frontend/eslint.txt', es));
  await p.screenshot({ path: path.join(out, `17_eslint_${v}.png`), fullPage: true });
  await b.close(); console.log('ok');
})();
