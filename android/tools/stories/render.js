// Rendert alle SVGs aus drawings/ als PNG nach build/png/ (benötigt Playwright + Chromium).
// Aufruf: node render.js <drawings-ordner> <ziel-ordner> [breite]
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

(async () => {
  const [src, dest, widthArg] = process.argv.slice(2);
  const width = Number(widthArg || 720);
  const height = Math.round(width * 300 / 480);
  fs.mkdirSync(dest, { recursive: true });
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width, height } });
  for (const file of fs.readdirSync(src).filter(f => f.endsWith('.svg')).sort()) {
    const svg = fs.readFileSync(path.join(src, file), 'utf8');
    await page.setContent(`<html><body style="margin:0">${svg.replace('<svg ', `<svg style="width:${width}px;height:${height}px;display:block" `)}</body></html>`);
    await page.screenshot({ path: path.join(dest, file.replace(/\.svg$/, '.png')), clip: { x: 0, y: 0, width, height } });
  }
  await browser.close();
})();
