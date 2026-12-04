# Google Play Store Listing Copy & Console Answers — Jorie

Ready-to-paste text and policy declarations for **Jorie** (`com.toby1907.jorie`).

---

## 1. Main Store Listing

- **App Name (max 30 chars):**
  `Jorie: Voice & Rich Journal` *(27 chars)*
  *(Alternative shorter title: `Jorie — Voice Journal`)*

- **Short Description (max 80 chars):**
  `Private offline voice & rich-text journal with photos, calendar, and PDF export.` *(80 chars)*

- **Full Description (max 4000 chars):**
  > Capture your day in words, voice, and photos with **Jorie** — a calm, private, offline-first journal designed around a tactile notebook feel.
  >
  > **Write Naturally**
  > • Rich-text notebook editor with lined and plain paper styles, bold/italic/underline, lists, headings, alignment, and custom text colors
  > • Freehand sketching & annotation right on the page
  > • Drag, resize, and arrange photos directly on your journal canvas
  >
  > **Record & Listen Seamlessly**
  > • Attach voice memos directly to any entry and play them back from the built-in top-bar media player with seek, ±5s skip, and 1x–2x playback speed
  > • Dedicated Media library and audio duration badges on your feed
  >
  > **Stay Organized & Private**
  > • Visual Calendar view with monthly navigation, daily agenda, and pre-dated entries
  > • Folders, tags, favorites, instant search, and quick-filter chips (All, Voice, Photos, Favorites)
  > • PIN lock protection for private entries — your data stays 100% on your device with no account required and no ads
  >
  > **Share & Export Anytime**
  > • Share entries as formatted Text, PDF, or attached Voice Audio
  > • Save notes anywhere on your device as PDF, TXT, Markdown, or HTML
  >
  > **Optional Offline Bible Companion (Opt-In)**
  > • Enable anytime during setup or in Settings for an offline Bible reader (public-domain WEB & KJV) with parallel split-screen reading, Red-Letter Words of Christ, color-coded bookmarks, instant search, and clickable scripture links inside your notes.
  > • Keep it off for a clean, distraction-free general journal.

- **Category:** Lifestyle (or Productivity)
- **Tags:** Journal, Diary, Voice Notes, Notes, Notebook

---

## 2. Release Notes (`en-US`, max 500 chars)

```text
Welcome to Jorie 1.0!
• Rich-text notebook editor with lined/plain paper, voice recording, inline media player, and floating photo boxes
• Calendar view, folders, favorites, PIN note locks, and instant search
• Share & Save As PDF, TXT, Markdown, HTML, or Voice Audio
• Optional opt-in Offline Bible Companion (WEB & KJV) in Settings
• 100% offline & private — your entries stay on your device
```

---

## 3. Privacy Policy URL

Enable **GitHub Pages** on `main` → `/docs` in repository Settings, then paste:
`https://toby1907.github.io/VoiceJournal/privacy-policy.html`

---

## 4. Data Safety Form Answers

- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data collected by your app encrypted in transit?** → *(N/A — no data collected)*
- **Account creation:** Not required
- **Ads:** No, my app does not contain ads
- **Offline-first statement:** All journal entries, voice memos, photos, PIN hashes, and preferences remain locally on the user's device.

---

## 5. App Access & Permissions Declarations

- **App Access:** All functionality is available without special login credentials.
- **`RECORD_AUDIO`:** Used strictly on-device when the user taps Record to attach a voice memo to a journal entry.
- **`CAMERA`:** Used strictly on-device when the user captures a photo inside a journal entry.
- **`READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED`:** Used by Jorie's in-app multi-select gallery picker so users can filter albums and insert photos into journal pages.
  > **Play Policy Note:** Google Play's Photo and Video Permissions policy scrutinizes `READ_MEDIA_IMAGES` for non-gallery apps. If Play Console requests migration during review, Jorie's gallery picker can be swapped to Android's system Photo Picker (`ActivityResultContracts.PickMultipleVisualMedia`) which requires zero broad storage permissions.

---

## 6. Graphics Assets Checklist

| Asset | Required Size | Location |
|---|---|---|
| High-Res App Icon | `512 × 512` PNG (32-bit, no alpha) | `play-store-assets/jorie-icon-512.png` |
| Feature Graphic | `1024 × 500` PNG/JPEG | `play-store-assets/jorie-feature-graphic-1024x500.png` |
| Phone Screenshots | At least 2 (recommended 4–6, 16:9 or 9:16) | Capture from emulator/device: Home feed, Notebook Editor + Voice Panel, Calendar, Share/Save As, Optional Bible Reader |
