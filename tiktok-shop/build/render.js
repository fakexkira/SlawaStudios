// node render.js : writes ../posts/<id>/<n>.jpg for every finished post
const { chromium } = require('playwright'), fs = require('fs'), path = require('path');
(async () => {
  const b = await chromium.launch(), p = await b.newPage({ viewport: { width: 1080, height: 1440 } });
  p.on('pageerror', e => { console.error(e); process.exit(1); });
  await p.goto('file://' + path.join(__dirname, 'render.html')); await p.evaluate(() => window.ready);
  const posts = await p.evaluate(() => POSTS);
  for (const post of posts) {
    const dir = path.join(__dirname, '../posts', post.id); fs.mkdirSync(dir, { recursive: true });
    for (const [i, s] of post.slides.entries()) { await p.evaluate(s => shot(s), s); await p.screenshot({ path: path.join(dir, `${i + 1}.jpg`), quality: 90, type: 'jpeg' }); }
    fs.writeFileSync(path.join(dir, 'caption.txt'), post.caption + '\n');
  }
  await b.close();
})();
