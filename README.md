# Doc Toolkit

Private, on-device portrait, document, image, and PDF utility suite available as both a **native Android app** (Kotlin + Jetpack Compose) and a **static web app**.

All files are processed locally on your device and never uploaded.

## Included Tools (22)

### Portraits & Identity
- **Portrait Background Remover** — Lightweight on-device human segmentation model (runs offline even on older Android phones) with hair-edge feathering, color-spill cleanup, transparent PNG export, studio backdrops, and soft background blur
- **Govt Photo & Sig Resizer** — 11 portal presets (PAN, Aadhaar, DL, Voter, Exam, US/UK/EU Visa) with non-distorted framing and optional strict KB cap
- **Passport Photo Maker** — 35×45mm portraits, optional studio white backdrop, and 4 / 6 / 8-copy printable sheets
- **Merge ID Cards** — Vertical stack or side-by-side layout
- **Photo Date Stamp** — Applicant name and DOP caption banner
- **Signature Clean-up** — Crisp black & white or transparent PNG signature extraction

### Image Studio
- **Compress Image (KB)**, **Exact Pixel Resize** (with aspect ratio lock), **Smart Crop**, **Rotate & Flip**, **Photo Enhancer** (brightness, contrast, saturation sliders), **Document Scanner**, **Watermark Studio**, **Format Converter** (JPG/PNG/WebP), **DPI Modifier** (200/300/600 DPI JFIF metadata)

### PDF Workbench
- **Compress PDF**, **Merge PDFs** (with reordering), **Extract Pages**, **Images to PDF** (A4 / US Letter / Fit), **PDF to Image**, **Rotate Document**, **Remove Page**

## Structure
- `app/` — Native Android application (Kotlin, Jetpack Compose, Material 3, bundled ML Kit Selfie Segmentation)
- `index.html`, `styles.css`, `script.js` — Companion browser web application
- `.github/workflows/build-apk.yml` — CI build (uses the runner's preinstalled Android SDK)

## Design
Cool paper / graphite ink with a deep spruce primary (soft mint in dark mode) and a restrained brass accent for bookmarks. A single typeface, Plus Jakarta Sans, in four static weights. Tool lists are flat hairline-divided rows, and each tool workspace pins its primary action to the bottom of the screen.
