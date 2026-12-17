# Home (TV launcher)

Maciej's home screen for the Xiaomi TV "Salon": a clock, a settings button, a row of apps and slowly
changing background photos — nothing else. Forked from
[nielsvanvelzen/tv-launcher](https://github.com/nielsvanvelzen/tv-launcher) (GPL-3.0) and cut down.

## Change what's on screen

- **Apps and their order:** edit `config/home.json` → `apps` (Android package names). Apps that aren't installed are skipped.
- **How often the photo changes:** `backgroundIntervalMinutes` in the same file.
- **Photos:** put JPEGs in `config/backgrounds/` (sources in `SOURCES.md`).

Then run `scripts/deploy.sh`. It builds, installs on the TV and makes this the only home app.
`scripts/restore-google-home.sh` gives the TV back to Google's home screen. See `CLAUDE.md` for the TV gotchas
and `docs/decisions.md` for why things are the way they are.
