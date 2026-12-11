# WEBDEV2 Week 16 — Defects & Root-Cause Repairs

**Student:** kian (2511051)  
**Branch:** `week16`

| ID | Summary | Reproduction | Expected vs. Actual | Root Cause | Fix & Retest |
|---|---|---|---|---|---|
| `DEF-01` | Mobile viewport (`375x812`) horizontal overflow | Open `http://localhost:8080/index.html` at `375x812`, sign in as `clinic_manager` | Expected `.card` widths `<= 360px` with `.table-wrap` scrolling internally. Actual: `.card` expanded to `553px`, clipping `Load Detail`, `Sign Out`, and `Refresh All`. | CSS Grid items inside `.layout` default to `min-width: auto`, expanding tracks to fit wide `<table>` elements instead of honoring `.table-wrap { overflow-x: auto }`. | Added `min-width: 0; max-width: 100%;` on `.layout`/`.card` and responsive `.controls` widths in `src/main/resources/static/styles.css`. Retested at `375x812`: `main` `360px`, `.card` `328px`, zero page overflow. |
| `DEF-02` | Stale error banners persisted across `Sign Out` / `Sign In` | Trigger `409` on `Delete Owner #1`, click `Sign Out`, sign in as `clinic_reader` | Expected clean banners for the newly signed-in user. Actual: `#owners-status` `409` banner stayed visible across sessions. | `handleLogout()` cleared `state.currentUser` without clearing DOM status banners or hiding `#detail-panel`. | Updated `handleLogout()` in `src/main/resources/static/app.js` to reset forms, clear all status banners, and hide `#detail-panel`. Retested: no stale banners remain after logout/re-login. |
