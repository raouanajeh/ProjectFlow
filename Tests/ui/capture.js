// Captures réelles d'une version de ProjectFlow démarrée en local.
// Usage : node capture.js <port_frontend> <port_backend> <dossier_sortie>
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const [front, back, out] = process.argv.slice(2);
const base = `http://localhost:${front}`;
fs.mkdirSync(out, { recursive: true });
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.launch({
    executablePath: '/usr/bin/google-chrome',
    headless: true,
    args: ['--no-sandbox', '--window-size=1440,900'],
    defaultViewport: { width: 1440, height: 900 },
  });
  const page = await browser.newPage();
  const errors = [];
  page.on('response', (r) => { if (r.url().includes('/api/') && r.status() >= 500) errors.push(`${r.status()} ${r.url()}`); });
  page.on('pageerror', (e) => errors.push(`JS: ${e.message}`));

  const shot = async (name, ms = 1500) => { await wait(ms); await page.screenshot({ path: path.join(out, name) }); console.log('capture', name); };

  await page.goto(`${base}/login`, { waitUntil: 'networkidle0' });
  await shot('01_connexion.png');

  await page.type('input[formcontrolname=email]', 'admin@projectflow.tn');
  await page.type('input[formcontrolname=password]', 'Admin@2026');
  await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), page.click('button[type=submit]')]);
  if (!page.url().includes('/dashboard')) throw new Error('connexion échouée : ' + page.url());
  await shot('02_dashboard.png', 3000);

  for (const [route, file] of [['projects', '03_projets.png'], ['tasks', '05_taches.png'], ['kanban', '06_kanban.png'],
                               ['team', '07_utilisateurs_equipe.png'], ['profile', '09_profil_parametres.png']]) {
    await page.goto(`${base}/${route}`, { waitUntil: 'networkidle0' });
    await shot(file);
  }

  // Détail du premier projet de la liste
  await page.goto(`${base}/projects`, { waitUntil: 'networkidle0' });
  const link = await page.$('a[href^="/projects/"]');
  if (link) {
    await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), link.click()]);
  } else {
    await page.goto(`${base}/projects/1`, { waitUntil: 'networkidle0' });
  }
  await shot('04_detail_projet.png');

  // Notifications : reçues par les membres d'équipe dans les données de démonstration -> connexion réelle de Yasmine
  await page.evaluate(() => localStorage.clear());
  await page.goto(`${base}/login`, { waitUntil: 'networkidle0' });
  await page.type('input[formcontrolname=email]', 'yasmine.hamdi@projectflow.tn');
  await page.type('input[formcontrolname=password]', 'Member@2026');
  await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), page.click('button[type=submit]')]);
  if (!page.url().includes('/dashboard')) throw new Error('connexion membre échouée : ' + page.url());
  await wait(2500);
  const clicked = await page.evaluate(() => {
    const b = [...document.querySelectorAll('button')].find((x) => (x.querySelector('mat-icon')?.textContent || '').trim().startsWith('notifications'));
    if (b) b.click();
    return !!b;
  });
  if (!clicked) throw new Error('bouton des notifications introuvable');
  await shot('08_notifications.png');

  // Swagger du backend
  await page.goto(`http://localhost:${back}/swagger-ui/index.html`, { waitUntil: 'networkidle0' });
  await shot('10_swagger.png');
  await page.screenshot({ path: path.join(out, '10b_swagger_complet.png'), fullPage: true });

  await browser.close();
  if (errors.length) { console.error('Erreurs relevées :\n' + errors.join('\n')); process.exit(2); }
  console.log('OK, aucune erreur serveur ni JavaScript relevée');
})().catch((e) => { console.error(e); process.exit(1); });
