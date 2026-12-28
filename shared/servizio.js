// Tiene l'app sul dispositivo, così si apre anche senza rete. FILES e LARGE li scrive la build: percorso e impronta di ogni file.
const FILES = {};
const LARGE = {};
const CACHE = "recha";

// Lo stesso controllo di recha.js: ogni browser scarica solo la versione che sa usare.
const modern = WebAssembly.validate(new Uint8Array([0, 97, 115, 109, 1, 0, 0, 0, 1, 5, 1, 95, 1, 120, 0]));
const wanted = { ...FILES, ...(modern ? LARGE.wasm : LARGE.js) };
const key = (path) => new URL(`${path}?v=${wanted[path]}`, registration.scope).href;

// La versione nuova si scarica tutta prima di sostituire la vecchia, che intanto continua a funzionare.
addEventListener("install", (event) => event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    await Promise.all(Object.keys(wanted).map(async (path) => {
        if (await cache.match(key(path))) return;
        const response = await fetch(key(path), { cache: "no-cache" });
        if (!response.ok) throw new Error(`${path}: ${response.status}`);
        await cache.put(key(path), response);
    }));
})()));

addEventListener("activate", (event) => event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    const keep = new Set(Object.keys(wanted).map(key));
    for (const request of await cache.keys()) if (!keep.has(request.url)) await cache.delete(request);
})()));

addEventListener("fetch", (event) => {
    if (event.request.method !== "GET" || !event.request.url.startsWith(registration.scope)) return;
    const path = decodeURIComponent(new URL(event.request.url).pathname.slice(new URL(registration.scope).pathname.length)) || "index.html";
    if (!(path in wanted)) return;
    event.respondWith(caches.open(CACHE).then((cache) => cache.match(key(path))).then((saved) => saved ?? fetch(event.request)));
});
