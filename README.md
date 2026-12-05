# AutoPulse

Privacy-first, offline-first native Android app (**Kotlin · Jetpack Compose · Material 3 · Room**) for complete vehicle ownership tracking: fuel & EV charging, maintenance/service book, offline OCR receipt scanning, and true cost of ownership (**TCO**).

## Features

- **Multi-Vehicle Garage:** Petrol, Diesel, LPG + Petrol, CNG + Petrol, Hybrid (HEV), Plug-in Hybrid (PHEV), and Electric (EV). Custom currencies (`₴`, `$`, `€`, `£`, `zł`) and units (`km`/`mi`, `L`/`gal`/`kWh`).
- **Accurate Full-to-Full Consumption Math:** Properly aggregates partial refills until the next full tank, isolates bi-fuel circuits (warm-up petrol never corrupts LPG consumption), handles missed refills cleanly, and detects sustained consumption spikes (+12% anomaly alerts).
- **Offline OCR Receipt Scanner:** Uses on-device ML Kit Text Recognition (`Camera` or `Gallery`) + custom parser for Ukrainian (OKKO, WOG, UPG, SOCAR, BRSM, Ukrnafta, Shell, AMIC, KLO) and international gas/EV receipts — zero cloud upload.
- **True Cost of Ownership (TCO):** Tracks fuel + maintenance, repairs, tires, insurance, wash, and taxes. Clearly compares **Fuel cost per km** vs **Total TCO per km**.
- **LPG / EV Savings & Payback:** Automatically calculates net savings vs petrol-only driving and tracks LPG kit payback progress.
- **Interactive Analytics:** Touch-interactive monthly TCO charts, tank-to-tank consumption trend with moving average, fuel price history, **Winter vs Summer seasonality**, **Gas Station rating**, driving mode breakdown, and expense categories.
- **Service Book & Reminders:** Mileage and/or date intervals with progress bars, 1-tap completion (auto-logs expense and shifts next interval), and daily local `WorkManager` notifications.
- **Trip Calculator:** Distance, round-trip, passenger cost splitting, fuel vs full TCO estimate.
- **Backup, Auto-Backup & Migration:**
  - Full AutoPulse JSON backup & restore + CSV export.
  - Scheduled `WorkManager` auto-backup to any user-selected folder (e.g., Google Drive / Documents).
  - Direct deduplicated import from **`prado-fuel` (JSON)** and legacy **«Паливомір» (`.db3`)**.
- **Themes & Languages:** Premium Automotive Dark, Crisp Light, and System themes; Ukrainian (`uk`) and English (`en`) with in-app switching.

## Building & Google Play Release

### Local / CI Debug Build & Tests
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

### Signed Release APK & AAB (Google Play)
Never commit keystores into Git. Provide signing credentials via either a gitignored `keystore.properties` file in the project root:
```properties
storeFile=release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```
or GitHub Actions repository secrets:
- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Then run:
```bash
./gradlew assembleRelease bundleRelease
```
