# Recia website

The page that presents the app, in Italian (`index.html`) and English (`en/index.html`). Plain HTML, CSS and JavaScript: nothing to build, no requests to other sites, no cookies.

To see it on your computer, run this in the folder and open http://localhost:8000:

    python3 -m http.server

- `js/prova.js`: the question at the top of the page, with its texts in both languages. The piano notes in `audio/` are five of the app's samples (`app/src/main/assets/piano`), converted to MP3.
- `img/`: screenshots of the app and link previews, one set per language, and the mascot.
- `font/`: Fredoka and Figtree, reduced to the Latin characters (SIL Open Font License, texts in `licenze/`).

## Publishing on GitHub Pages

The folder is called `docs` because GitHub Pages can serve it directly. The repository has to be public (or on a paid plan).

1. In Settings > Pages choose "Deploy from a branch", then `main` and `/docs`.
2. The site appears at https://mbarbieri.github.io/recia/. From then on, every change to `docs` on `main` updates it. At a different address, update the `hreflang` and `og:` lines in the two pages.

The download button points to the file `recia.apk` of the latest GitHub release, so every release must include an APK with that exact name. Do not release an APK signed with `app/prototipo.keystore`: its password is public, so anyone could sign an "update".
