# The old address

What https://matteo.barbieri.xyz/recha/ serves since Recha moved to https://recha.stratodev.org. Browsers keep progress per address, so `app/` reads the progress saved there and opens the new address with it after the `#`, a part of the URL that is never sent over the network. `app/sw.js` replaces the service worker of the old app, which would otherwise keep serving it from the device.

Published by `.github/workflows/vecchio-indirizzo.yml`, with Settings > Pages > Source set to "GitHub Actions". Do not remove it: people who come back after months still need it.
