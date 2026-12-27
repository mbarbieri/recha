// Disegna le icone della versione web dall'icona Android. Uso: node tools/prepara_icone_web.js (richiede playwright)
const fs = require("fs");
const path = require("path");
const { chromium } = require("playwright");

const root = path.join(__dirname, "..");
const vector = fs.readFileSync(path.join(root, "app/src/main/res/drawable/ic_launcher_foreground.xml"), "utf8");
const attribute = (tag, name) => tag.match(new RegExp(`android:${name}="([^"]*)"`))?.[1];
const paths = [...vector.matchAll(/<path [^>]*>/g)].map(([tag]) => {
    const stroke = attribute(tag, "strokeColor");
    return `<path d="${attribute(tag, "pathData")}" fill="${attribute(tag, "fillColor") ?? "none"}"`
        + (stroke ? ` stroke="${stroke}" stroke-width="${attribute(tag, "strokeWidth")}" stroke-linejoin="round" stroke-linecap="round"` : "") + "/>";
});
// Android mostra solo i 72 punti centrali dei 108 del disegno.
const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72" width="100%" height="100%">
<rect x="18" y="18" width="72" height="72" fill="#2F4FDB"/><g transform="translate(24 24.5) scale(.25)">${paths.join("")}</g></svg>`;

(async () => {
    const browser = await chromium.launch();
    for (const [name, size] of [["apple-180", 180], ["192", 192], ["512", 512]]) {
        const page = await browser.newPage({ viewport: { width: size, height: size } });
        await page.setContent(`<body style="margin:0;height:100vh">${svg}</body>`);
        await page.screenshot({ path: path.join(root, `shared/src/webMain/resources/icone/${name}.png`) });
    }
    await browser.close();
})();
