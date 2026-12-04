# Google Play Release Guide — Jorie (`com.toby1907.jorie`)

This checklist covers generating your upload keystore, building a signed Android App Bundle (`.aab`), and completing the Google Play Console submission.

## 1. Release Configuration Summary
- **Application ID:** `com.toby1907.jorie`
- **Target / Compile SDK:** Android 15 (API 35)
- **Min SDK:** Android 7.0 (API 24)
- **Version:** `1.0.0` (`versionCode = 1`, overrideable via `-PversionCode=2 -PversionName=1.0.1`)
- **R8 Code Minification & Resource Shrinking:** Enabled in `release` (`app/proguard-rules.pro`)
- **Native Debug Symbols:** Included automatically (`debugSymbolLevel = 'FULL'`)
- **Auto Backup Rules:** Backs up user notes, bookmarks, and preferences while excluding static offline Bible SQLite assets (`backup_rules.xml`, `data_extraction_rules.xml`)
- **Store Hi-Res Icon (512×512 PNG):** `play-store-assets/jorie-icon-512.png`
- **Feature Graphic (1024×500 PNG):** `play-store-assets/jorie-feature-graphic-1024x500.png`
- **Ready-to-Paste Listing Copy & Data Safety Answers:** `play-store-assets/PLAY_STORE_LISTING.md`
- **Privacy Policy (GitHub Pages ready):** `docs/privacy-policy.html` & `PRIVACY_POLICY.md`

---

## 2. Generate Your Upload Keystore (One-Time Setup)
Never commit your keystore or passwords to Git (`*.jks` and `keystore.properties` are gitignored).

```bash
keytool -genkey -v \
  -keystore jorie-upload-keystore.jks \
  -alias jorie-upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

> Store a secure backup of `jorie-upload-keystore.jks` and its passwords in a password manager.

---

## 3. Configure Signing Locally or in CI
Copy `keystore.properties.template` to `keystore.properties` in the repository root and fill in your credentials:

```properties
storeFile=jorie-upload-keystore.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=jorie-upload
keyPassword=YOUR_KEY_PASSWORD
```

Alternatively, export environment variables:
```bash
export JORIE_KEYSTORE_FILE=/path/to/jorie-upload-keystore.jks
export JORIE_KEYSTORE_PASSWORD=...
export JORIE_KEY_ALIAS=jorie-upload
export JORIE_KEY_PASSWORD=...
```

---

## 4. Build the Signed Release App Bundle (`.aab`)
```bash
./gradlew clean testDebugUnitTest lintRelease bundleRelease
```

To bump version numbers on subsequent releases:
```bash
./gradlew bundleRelease -PversionCode=2 -PversionName=1.0.1
```

Upload artifacts generated:
- **Play App Bundle:** `app/build/outputs/bundle/release/app-release.aab`
- **R8 Deobfuscation Mapping:** `app/build/outputs/mapping/release/mapping.txt` (upload in Play Console → Release → App bundle explorer → Downloads / Deobfuscation files if needed)

---

## 5. Google Play Console Checklist
1. **Play App Signing:** Opt in when creating the app so Google manages the distribution key and your keystore serves as the upload key.
2. **Privacy Policy URL:** Enable GitHub Pages (`Settings → Pages → Deploy from branch: main /docs`) and enter:
   `https://toby1907.github.io/VoiceJournal/privacy-policy.html`
3. **Data Safety Form:** Declare that Jorie does **not** collect or share user data with third parties (all entries, audio memos, photos, and optional Bible bookmarks stay on-device). See `play-store-assets/PLAY_STORE_LISTING.md` for copy-ready answers.
4. **Permissions Declaration:**
   - `RECORD_AUDIO`: Used strictly when the user taps Record to attach a voice memo to a journal entry.
   - `CAMERA`: Used when the user captures a photo to insert into a journal entry.
   - `READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED`: Used by Jorie's multi-select in-app gallery to attach photos to journal pages. *(Note: If Play review requests Android Photo Picker migration for `READ_MEDIA_IMAGES`, Jorie can be switched to `ActivityResultContracts.PickMultipleVisualMedia`.)*
5. **Store Listing Assets & Copy:**
   - Copy/paste title, short/full description, and release notes from `play-store-assets/PLAY_STORE_LISTING.md`
   - App icon: `play-store-assets/jorie-icon-512.png` (512×512 PNG)
   - Feature graphic: `play-store-assets/jorie-feature-graphic-1024x500.png` (1024×500 PNG)
   - At least 2 phone screenshots (recommend Home feed, Notebook editor with voice panel, Calendar view, Share/Save As sheet, and optional Bible reader).
6. **Content Rating & Target Audience:** Complete the IARC questionnaire (Everyone / PEGI 3; No ads; No user-to-user chat).
7. **Closed / Internal Testing:** Upload the signed `app-release.aab` to the **Internal testing** track first to verify the Play Pre-Launch Report passes with 0 crashes before promoting to Production.
