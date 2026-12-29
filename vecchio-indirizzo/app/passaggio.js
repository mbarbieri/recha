// Porta al nuovo indirizzo chi apre Recha da quello vecchio, con i suoi progressi. Qui non si cancella niente.
(() => {
    const NEW = "https://recha.stratodev.org/app/";
    const PREFIX = "recha.";
    const MOVED = "recha-passato";
    // Le scelte del dispositivo: passano, ma non sono progressi.
    const CHOICES = ["lingua", "aspetto", "statistiche"];

    const read = (key) => localStorage.getItem(PREFIX + key);
    const italian = { ITALIAN: true, ENGLISH: false }[read("lingua")]
        ?? (navigator.languages || []).find((l) => /^(it|en)/i.test(l))?.toLowerCase().startsWith("it") ?? false;
    const tr = (it, en) => italian ? it : en;
    document.documentElement.lang = italian ? "it" : "en";

    // Lo stesso formato del file dei progressi (lesson/Backup.kt), che salta le righe che non conosce.
    const keys = Object.keys(localStorage).filter((key) => key.startsWith(PREFIX)).map((key) => key.slice(PREFIX.length)).sort();
    const text = ["Recha 1", ...keys.map((key) => `${key}=${read(key)}`), "fine"].join("\n") + "\n";
    const hasProgress = keys.some((key) => !CHOICES.includes(key));
    const target = keys.length ? `${NEW}#progressi=${encodeURIComponent(text)}` : NEW;

    const main = document.getElementById("testo");
    const standalone = navigator.standalone || matchMedia("(display-mode: standalone)").matches;
    const apple = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);

    const element = (tag, content, parent = main) => {
        const node = document.createElement(tag);
        if (content) node.textContent = content;
        parent.append(node);
        return node;
    };
    const button = (label, action, parent) => { element("button", label, parent).onclick = action; };

    async function save() {
        const name = tr("recha-progressi.txt", "recha-progress.txt");
        const file = new File([text], name, { type: "text/plain" });
        if (navigator.canShare?.({ files: [file] })) {
            try { return await navigator.share({ files: [file] }); } catch (error) { if (error.name === "AbortError") return; }
        }
        const link = element("a", "", document.body);
        link.href = URL.createObjectURL(file);
        link.download = name;
        link.click();
        link.remove();
    }

    // L'icona sulla schermata Home di iPhone ha una memoria sua, che nessun'altra pagina può leggere: i progressi passano con un file.
    function guideApple() {
        element("h1", tr("Recha ha un nuovo indirizzo", "Recha has a new address"));
        const steps = element("ol");
        if (hasProgress) {
            const first = element("li", tr("Salva i tuoi progressi in un file.", "Save your progress to a file."), steps);
            button(tr("Salva i progressi", "Save my progress"), save, first);
        }
        const open = element("li", tr("Apri Safari, vai su recha.stratodev.org/app e aggiungi Recha alla schermata Home.", "Open Safari, go to recha.stratodev.org/app and add Recha to your Home Screen."), steps);
        button(tr("Copia l’indirizzo", "Copy the address"), async (event) => {
            const pressed = event.currentTarget;
            try { await navigator.clipboard.writeText(NEW); pressed.textContent = tr("Copiato", "Copied"); } catch { pressed.textContent = NEW; }
        }, open);
        if (hasProgress) element("li", tr("Apri la nuova icona, tocca «Importa i miei progressi» e scegli il file.", "Open the new icon, tap “Import my progress” and choose the file."), steps);
        element("li", tr("Quando nella nuova app c’è tutto, puoi togliere questa icona.", "Once the new app has everything, you can remove this icon."), steps);
    }

    function leave() {
        localStorage.setItem(MOVED, "1");
        location.replace(target);
    }

    // Prima di lasciare questa pagina ci si assicura che il nuovo indirizzo risponda.
    async function go() {
        main.replaceChildren();
        element("p", tr("Un momento…", "One moment…"));
        try {
            const response = await fetch(NEW + "manifest.webmanifest", { cache: "no-store" });
            if (!response.ok) throw new Error(response.status);
        } catch {
            // Chi è già passato può avere la nuova app sul dispositivo, che si apre anche senza rete.
            if (localStorage.getItem(MOVED)) return leave();
            main.replaceChildren();
            element("h1", tr("Recha ha un nuovo indirizzo", "Recha has a new address"));
            element("p", tr("Per passarci serve la connessione, solo questa volta. I tuoi progressi sono al sicuro.", "You need a connection to move there, just this once. Your progress is safe."));
            button(tr("Riprova", "Try again"), go);
            return;
        }
        // Da un'icona sulla schermata Home il nuovo indirizzo si apre con la barra del browser: conviene rifare l'icona.
        if (!standalone) return leave();
        main.replaceChildren();
        element("h1", tr("Recha ha un nuovo indirizzo", "Recha has a new address"));
        element("p", tr("I tuoi progressi vengono con te. Dopo, dal menu del browser, aggiungi di nuovo Recha alla schermata Home e togli questa icona.", "Your progress comes with you. Then, from the browser menu, add Recha to your Home Screen again and remove this icon."));
        button(tr("Vai alla nuova Recha", "Go to the new Recha"), leave);
    }

    if ("serviceWorker" in navigator) navigator.serviceWorker.register("sw.js").catch(() => {});
    if (apple && standalone) guideApple(); else go();
})();
