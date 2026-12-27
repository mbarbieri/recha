// Le parti dell'app che dipendono dal browser. Il codice Kotlin le chiama attraverso Bridge.kt.
globalThis.ponte = (() => {
    const RATE = 44100;
    // Il sito personale sta sullo stesso dominio: le chiavi dell'app si distinguono dal prefisso.
    const PREFIX = "recha.";

    let context = null;
    let current = null;
    let microphone = null;

    // Su iPhone «playback» fa sentire i suoni anche in modalità silenziosa; il microfono richiede l'altro tipo.
    const session = (type) => { if (navigator.audioSession) navigator.audioSession.type = type; };

    function audio() {
        if (!context) {
            session("playback");
            context = new AudioContext({ sampleRate: RATE, latencyHint: "interactive" });
        }
        return context;
    }

    // Il browser lascia suonare solo dopo un tocco, e su iPhone può sospendere l'audio dopo una telefonata.
    const wake = () => { if (audio().state !== "running") context.resume().catch(() => {}); };
    for (const event of ["pointerdown", "pointerup", "touchend", "click", "keydown"]) addEventListener(event, wake, true);

    async function load(path) {
        const response = await fetch(path);
        if (!response.ok) throw new Error(path + ": " + response.status);
        const decoder = new OfflineAudioContext(1, 1, RATE);
        return (await decoder.decodeAudioData(await response.arrayBuffer())).getChannelData(0);
    }

    function stop() {
        if (!current) return;
        const { source, gain } = current;
        current = null;
        // Una dissolvenza brevissima evita lo schiocco.
        gain.gain.setTargetAtTime(0, context.currentTime, 0.004);
        source.stop(context.currentTime + 0.03);
    }

    function closeMicrophone() {
        if (!microphone) return;
        microphone.stream.getTracks().forEach((track) => track.stop());
        microphone.context.close();
        microphone = null;
        session("playback");
    }

    async function openMicrophone() {
        closeMicrophone();
        session("play-and-record");
        try {
            // I filtri pensati per il parlato rovinano le note tenute.
            const stream = await navigator.mediaDevices.getUserMedia({
                audio: { echoCancellation: false, noiseSuppression: false, autoGainControl: false },
            });
            const input = new AudioContext();
            const analyser = input.createAnalyser();
            analyser.fftSize = 8192;
            input.createMediaStreamSource(stream).connect(analyser);
            await input.resume();
            microphone = { stream, context: input, analyser, buffer: new Float32Array(analyser.fftSize) };
            return true;
        } catch (error) {
            session("playback");
            return false;
        }
    }

    return {
        loadSample: (path, done) => { load(path).then(done, () => done(null)); },
        play(samples) {
            stop();
            const output = audio();
            const buffer = output.createBuffer(1, samples.length, RATE);
            buffer.copyToChannel(samples, 0);
            const source = output.createBufferSource();
            const gain = output.createGain();
            source.buffer = buffer;
            source.connect(gain).connect(output.destination);
            const start = output.currentTime + 0.02;
            const playing = { source, gain, start, moved: performance.now(), last: 0 };
            source.onended = () => { if (current === playing) current = null; };
            source.start(start);
            current = playing;
        },
        position() {
            if (!current) return -1;
            const now = context.currentTime;
            if (now !== current.last) {
                current.last = now;
                current.moved = performance.now();
            } else if (performance.now() - current.moved > 3000) {
                // Se l'uscita audio si blocca non si resta in attesa per sempre.
                stop();
                return -1;
            }
            return Math.max(0, now - current.start - (context.outputLatency || context.baseLatency || 0));
        },
        stop,

        openMicrophone: (done) => { openMicrophone().then(done); },
        readMicrophone(window) {
            if (!microphone) return;
            const { analyser, buffer, context: input } = microphone;
            analyser.getFloatTimeDomainData(buffer);
            const ratio = input.sampleRate / RATE;
            const first = buffer.length - 1 - (window.length - 1) * ratio;
            for (let i = 0; i < window.length; i++) {
                const position = first + i * ratio;
                const index = Math.floor(position);
                const next = buffer[Math.min(index + 1, buffer.length - 1)];
                window[i] = buffer[index] + (next - buffer[index]) * (position - index);
            }
        },
        closeMicrophone,

        read: (key) => localStorage.getItem(PREFIX + key),
        write: (key, value) => localStorage.setItem(PREFIX + key, value),
        remove: (key) => localStorage.removeItem(PREFIX + key),

        languages: () => navigator.languages.join(","),
        setLanguage: (code) => { document.documentElement.lang = code; },
        uptimeMillis: () => performance.now(),
        onVisible(changed) {
            document.addEventListener("visibilitychange", () => changed(!document.hidden));
        },
        onBack(pressed) { addEventListener("popstate", pressed); },
        holdBack() { if (!history.state?.recha) history.pushState({ recha: true }, ""); },
        needsInstall() {
            const apple = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
            return apple && !navigator.standalone && !matchMedia("(display-mode: standalone)").matches;
        },
        bottomInset: () => parseFloat(getComputedStyle(document.documentElement).paddingBottom) || 0,
        ready() {
            document.getElementById("attesa")?.remove();
            // Chiede al browser di non cancellare i progressi quando lo spazio scarseggia.
            navigator.storage?.persist?.().catch(() => {});
        },
    };
})();
