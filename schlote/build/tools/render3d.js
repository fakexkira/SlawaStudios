const { chromium } = require('playwright'); const fs = require('fs');
const jobs = [
  ['bell', 1800, 1800, ''], ['chimney', 1400, 2400, ''], ['chart', 2600, 1500, '&v=[35,142,240]'],
  ['book', 2200, 1800, ''], ['rings', 2000, 2000, ''], ['city', 2667, 1500, ''], ['werk', 2667, 1500, ''], ['spulen', 1500, 1792, ''], ['zahnrad', 1500, 1630, ''] ].filter(j => !process.argv[2] || process.argv.slice(2).includes(j[0]));
(async () => {
  const b = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  for (const [s, w, h, extra] of jobs) {
    const p = await b.newPage({ viewport: { width: w, height: h } });
    p.on('console', m => console.log(s, m.text())); p.on('pageerror', e => console.log(s, 'ERR', e.message));
    await p.goto(`http://127.0.0.1:8765/r3d/scene.html?s=${s}&w=${w}&h=${h}${extra}`);
    await p.waitForFunction('window.__done === true', null, { timeout: 300000 });
    const data = await p.evaluate(() => document.querySelector('canvas').toDataURL('image/png'));
    fs.writeFileSync(`out3d/${s}.png`, Buffer.from(data.split(',')[1], 'base64'));
    fs.writeFileSync(`out3d/${s}.json`, JSON.stringify(await p.evaluate(() => window.__meta)));
    console.log('rendered', s); await p.close();
  }
  await b.close();
})();
