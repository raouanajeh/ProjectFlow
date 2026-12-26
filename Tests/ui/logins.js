// Connexion de chaque compte de démonstration depuis l'URL racine, puis contrôle du tableau de bord.
// Usage : node logins.js <port_frontend>
const puppeteer = require('puppeteer-core');
const base = 'http://localhost:' + process.argv[2];
const accounts = [['admin@projectflow.tn','Admin@2026'],['sana.trabelsi@projectflow.tn','Manager@2026'],['karim.gharbi@projectflow.tn','Manager@2026'],
  ['yasmine.hamdi@projectflow.tn','Member@2026'],['mehdi.jlassi@projectflow.tn','Member@2026'],['ines.mansour@projectflow.tn','Member@2026'],['walid.ayari@projectflow.tn','Member@2026']];
(async () => {
  const b = await puppeteer.launch({ executablePath: '/usr/bin/google-chrome', headless: true, args: ['--no-sandbox'], defaultViewport: { width: 1366, height: 768 } });
  let pass = 0, total = 0; const errs = [];
  const attempt = async (email, pwd, expectOk) => {
    const ctx = await b.createBrowserContext(); const p = await ctx.newPage(); p.on('pageerror', (e) => errs.push(e.message));
    await p.goto(base + '/', { waitUntil: 'networkidle0' });
    await p.type('input[formcontrolname=email]', email); await p.type('input[formcontrolname=password]', pwd);
    await p.click('button[type=submit]'); await new Promise((r) => setTimeout(r, 2500));
    const r = await p.evaluate(() => ({ url: location.pathname, h1: document.querySelector('h1')?.textContent.trim(),
      stats: document.querySelectorAll('.stat strong').length, user: document.querySelector('.sidebar, aside, nav')?.innerText.includes('ProjectFlow'),
      err: document.body.innerText.match(/(incorrect|invalide|Identifiants)[^\n]*/i)?.[0] }));
    const ok = expectOk ? (r.url === '/dashboard' && r.h1 === 'Tableau de bord' && r.stats === 6) : (r.url === '/login' && !!r.err);
    total++; if (ok) pass++;
    console.log(ok ? '[OK ]' : '[ECHEC]', email, expectOk ? `-> ${r.url}, "${r.h1}", ${r.stats} indicateurs` : `refusé -> ${r.url}, message : ${r.err}`);
    await ctx.close();
  };
  for (const [e, w] of accounts) await attempt(e, w, true);
  await attempt('admin@projectflow.tn', 'Mauvais@2026', false);
  await b.close();
  console.log(`Connexions : ${pass}/${total}` + (errs.length ? ' ; erreurs JS : ' + errs.join(' | ') : ' ; aucune erreur JavaScript'));
  process.exit(pass === total ? 0 : 1);
})();
