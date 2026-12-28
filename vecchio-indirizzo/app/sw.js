// Sostituisce il programma che teneva l'app sul dispositivo: senza, chi l'ha già aperta resterebbe per sempre sulla versione vecchia.
const CACHE = "recha-passaggio";
const PAGE = ["./", "passaggio.js", "fennec.svg"];

addEventListener("install", (event) => {
    skipWaiting();
    event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(PAGE.map((path) => new Request(path, { cache: "no-cache" })))));
});

addEventListener("activate", (event) => event.waitUntil(clients.claim()));

const respond = async (request) => {
    // All'apertura c'è la pagina di passaggio, anche senza rete. Il browser può avere ancora in memoria quella vecchia: si chiede sempre se è cambiata.
    if (request.mode === "navigate") return fetch(request.url, { cache: "no-cache" }).catch(() => caches.open(CACHE).then((cache) => cache.match("./")));
    // La vecchia app può essere ancora aperta, a metà di una lezione: i suoi file restano a disposizione.
    const old = await (await caches.open("recha")).match(request, { ignoreSearch: true });
    if (old && !request.url.endsWith("/fennec.svg")) return old;
    return fetch(request).catch(async () => (await (await caches.open(CACHE)).match(request)) ?? Response.error());
};

addEventListener("fetch", (event) => {
    if (event.request.method === "GET" && event.request.url.startsWith(registration.scope)) event.respondWith(respond(event.request));
});
