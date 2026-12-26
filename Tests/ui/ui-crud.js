// Scénario CRUD réel dans l'interface Angular (Chrome) avec vérification de chaque étape par l'API.
// Usage : node ui-crud.js <port_frontend> <port_backend> <dossier_captures>
// Les données créées (projet + tâche) sont supprimées à la fin, par l'interface.
const puppeteer = require('puppeteer-core');
const path = require('path');
const [front, back, out] = process.argv.slice(2);
const base = `http://localhost:${front}`;
const api = `http://localhost:${back}/api`;
const wait = (ms) => new Promise((r) => setTimeout(r, ms));
const stamp = Date.now().toString().slice(-6);
const NAME = `Projet démo UI ${stamp}`;
const TASK = `Tâche démo UI ${stamp}`;
const results = [];
const ok = (label, cond) => { results.push([label, !!cond]); console.log(cond ? '[OK ]' : '[ECHEC]', label); };

(async () => {
  const login = await fetch(`${api}/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: 'sana.trabelsi@projectflow.tn', password: 'Manager@2026' }) }).then((r) => r.json());
  const get = (p) => fetch(api + p, { headers: { Authorization: `Bearer ${login.token}` } }).then((r) => r.json());
  // Nettoyage d'une exécution précédente interrompue
  for (const p of await get('/projects')) {
    if (p.name.startsWith('Projet démo UI')) {
      await fetch(`${api}/projects/${p.id}`, { method: 'DELETE', headers: { Authorization: `Bearer ${login.token}` } });
      console.log('nettoyage : projet d\'essai précédent supprimé', p.id);
    }
  }
  const findProject = async () => (await get('/projects')).find((p) => p.name.startsWith(NAME));

  const browser = await puppeteer.launch({ executablePath: '/usr/bin/google-chrome', headless: true,
    args: ['--no-sandbox'], defaultViewport: { width: 1440, height: 900 } });
  const page = await browser.newPage();
  const errors = [];
  page.on('response', (r) => { if (r.url().includes('/api/') && r.status() >= 500) errors.push(`${r.status()} ${r.url()}`); });
  page.on('pageerror', (e) => errors.push(`JS: ${e.message}`));

  const clickText = async (text, scope = 'button, a, [role=menuitem], mat-option') => {
    const done = await page.evaluate((t, s) => {
      const el = [...document.querySelectorAll(s)].reverse()
        .find((e) => e.offsetParent !== null && !e.disabled && e.textContent.replace(/\s+/g, ' ').includes(t));
      if (el) el.click();
      return !!el;
    }, text, scope);
    if (!done) throw new Error(`élément introuvable : ${text}`);
    await wait(700);
  };
  const fill = async (selector, value) => {
    await page.click(selector, { clickCount: 3 });
    await page.keyboard.press('Backspace');
    await page.type(selector, value);
  };
  const choose = async (control, optionText) => {
    await page.click(`mat-dialog-container mat-select[formcontrolname=${control}]`);
    await wait(500);
    await clickText(optionText, 'mat-option');
  };
  const shot = async (name) => { await wait(800); await page.screenshot({ path: path.join(out, name) }); };

  // URL racine en visiteur : redirection vers /login et formulaire réellement visible (non vide, à l'écran)
  await page.goto(`${base}/`, { waitUntil: 'networkidle0' });
  await wait(800);
  const formBox = await page.evaluate(() => {
    const f = document.querySelector('form input[formcontrolname=email]');
    const r = f && f.getBoundingClientRect();
    return r ? { w: r.width, h: r.height, x: r.x, inView: r.right <= innerWidth && r.bottom <= innerHeight } : null;
  });
  ok('URL racine « / » : redirection vers /login et formulaire visible',
    page.url().endsWith('/login') && formBox && formBox.w > 0 && formBox.h > 0 && formBox.inView);
  await shot('00_accueil_url_racine.png');

  // Connexion par le formulaire
  await page.type('input[formcontrolname=email]', 'sana.trabelsi@projectflow.tn');
  await page.type('input[formcontrolname=password]', 'Manager@2026');
  await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), page.click('button[type=submit]')]);
  ok('Connexion du chef de projet par le formulaire', page.url().includes('/dashboard'));
  await page.goto(`${base}/`, { waitUntil: 'networkidle0' });
  ok('URL racine « / » une fois connecté : tableau de bord', page.url().endsWith('/dashboard'));

  // CREATE projet
  await page.goto(`${base}/projects`, { waitUntil: 'networkidle0' });
  await clickText('Nouveau projet');
  await fill('mat-dialog-container input[formcontrolname=name]', NAME);
  await fill('mat-dialog-container textarea[formcontrolname=description]', 'Créé par le test d\'interface');
  await fill('mat-dialog-container input[formcontrolname=startDate]', '05/01/2027');
  await fill('mat-dialog-container input[formcontrolname=deadline]', '30/06/2027');
  await shot('20_crud_formulaire_projet.png');
  await clickText('Enregistrer', 'mat-dialog-container button');
  await wait(1500);
  let project = await findProject();
  ok('Ajouter un projet (formulaire -> POST /api/projects -> base)', project && project.deadline === '2027-06-30');

  // RECHERCHE projet
  await page.goto(`${base}/projects`, { waitUntil: 'networkidle0' });
  await page.type('input[matinput]', stamp);
  await wait(1500);
  const cards = await page.evaluate(() => [...document.querySelectorAll('article.project')].map((a) => a.textContent));
  ok('Rechercher un projet (1 résultat filtré)', cards.length === 1 && cards[0].includes(NAME));
  await shot('21_crud_recherche_projet.png');

  // DETAIL + UPDATE projet
  await page.click('article.project');
  await wait(2500);
  ok('Consulter le détail du projet', page.url().includes(`/projects/${project.id}`));
  await clickText('Modifier');
  await fill('mat-dialog-container input[formcontrolname=name]', `${NAME} (modifié)`);
  await clickText('Enregistrer', 'mat-dialog-container button');
  await wait(1500);
  project = await findProject();
  ok('Modifier un projet (PUT /api/projects/{id})', project && project.name.endsWith('(modifié)'));

  // CREATE tâche avec affectation
  await clickText('Nouvelle tâche');
  await fill('mat-dialog-container input[formcontrolname=title]', TASK);
  await choose('priority', 'Haute');
  await clickText('Enregistrer', 'mat-dialog-container button');
  await wait(1500);
  let task = (await get(`/tasks?projectId=${project.id}`)).find((t) => t.title === TASK);
  ok('Ajouter une tâche au projet (POST /api/tasks)', task && task.priority === 'HIGH');

  // Ajouter Yasmine au projet pour pouvoir lui affecter la tâche
  await clickText('Ajouter');
  await page.click('mat-dialog-container mat-select');
  await wait(500);
  await clickText('Yasmine', 'mat-option');
  await clickText('Ajouter', 'mat-dialog-container button');
  await wait(1500);
  const members = await get(`/projects/${project.id}/members`);
  ok('Ajouter un membre au projet', members.some((m) => m.fullName === 'Yasmine Hamdi'));

  // FILTRER + ASSIGNER + STATUT depuis la liste des tâches
  await page.goto(`${base}/tasks`, { waitUntil: 'networkidle0' });
  await page.type('input[formcontrolname=search]', stamp);
  await wait(1500);
  const rows = await page.evaluate(() => document.querySelectorAll('tr.mat-mdc-row').length);
  ok('Filtrer les tâches par texte (1 ligne)', rows === 1);
  await shot('22_crud_filtre_taches.png');

  await page.click('button[aria-label^="Actions pour"]');
  await wait(500);
  await clickText('Modifier', '[role=menuitem]');
  await choose('assigneeId', 'Yasmine');
  await clickText('Enregistrer', 'mat-dialog-container button');
  await wait(1500);
  task = (await get(`/tasks?projectId=${project.id}`)).find((t) => t.title === TASK);
  ok('Assigner la tâche à un membre', task && task.assignee && task.assignee.fullName === 'Yasmine Hamdi');

  await page.click('button.status-btn');
  await wait(500);
  await clickText('En cours', '[role=menuitem]');
  await wait(1500);
  task = (await get(`/tasks?projectId=${project.id}`)).find((t) => t.title === TASK);
  ok('Modifier le statut (PATCH /api/tasks/{id}/status)', task && task.status === 'IN_PROGRESS');
  await shot('23_crud_statut_modifie.png');

  // Notification reçue par Yasmine
  const yLogin = await fetch(`${api}/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: 'yasmine.hamdi@projectflow.tn', password: 'Member@2026' }) }).then((r) => r.json());
  const notifs = await fetch(`${api}/notifications`, { headers: { Authorization: `Bearer ${yLogin.token}` } }).then((r) => r.json());
  ok('Notification d\'affectation créée pour le membre', JSON.stringify(notifs).includes(TASK));

  // DELETE tâche
  await page.click('button[aria-label^="Actions pour"]');
  await wait(500);
  await clickText('Supprimer', '[role=menuitem]');
  await shot('24_crud_confirmation_suppression.png');
  await clickText('Supprimer', 'mat-dialog-container button');
  await wait(1500);
  task = (await get(`/tasks?projectId=${project.id}`)).find((t) => t.title === TASK);
  ok('Supprimer la tâche (DELETE /api/tasks/{id})', !task);

  // DELETE projet
  await page.goto(`${base}/projects/${project.id}`, { waitUntil: 'networkidle0' });
  await page.click('button[aria-label="Plus d\'actions"]');
  await wait(500);
  await clickText('Supprimer', '[role=menuitem]');
  await clickText('Supprimer', 'mat-dialog-container button');
  await wait(1500);
  ok('Supprimer le projet (DELETE /api/projects/{id})', !(await findProject()));

  // Responsive : tableau de bord en largeur mobile
  await page.setViewport({ width: 390, height: 844, isMobile: true });
  await page.goto(`${base}/dashboard`, { waitUntil: 'networkidle0' });
  await wait(2500);
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  ok('Affichage mobile 390 px sans défilement horizontal', overflow <= 1);
  await page.screenshot({ path: path.join(out, '25_responsive_mobile.png') });

  await browser.close();
  ok('Aucune erreur serveur (5xx) ni JavaScript pendant le scénario', errors.length === 0);
  if (errors.length) console.log(errors.join('\n'));
  const passed = results.filter((r) => r[1]).length;
  console.log(`\nScénario d'interface : ${passed}/${results.length}`);
  process.exit(passed === results.length ? 0 : 1);
})().catch((e) => { console.error('ARRET :', e.message); console.log(results.map((r) => (r[1] ? 'OK ' : 'KO ') + r[0]).join('\n')); process.exit(1); });
