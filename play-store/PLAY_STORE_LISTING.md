# Kboard — Google Play Store Submission Kit

Everything in the app (`com.kmn.kboard`, version `2.0`, `versionCode = 2`, `targetSdk = 36`, zero permissions, zero ads, R8 shrinking enabled) is ready for Google Play.

---

## 1. Ready-to-Upload Files in This Folder

- **`play-store/app_icon_512x512.png`** — 512 × 512 px PNG App Icon
- **`play-store/feature_graphic_1024x500.png`** — 1024 × 500 px PNG Feature Graphic
- **`play-store/privacy-policy.html`** — Ready-to-host Privacy Policy (host for free on GitHub Pages, Google Sites, or Cloudflare Pages and paste the public HTTPS URL into Play Console)

---

## 2. Export Your Signed `.aab` from AI Studio

1. Open the **Settings / Export menu** in AI Studio and choose **Generate AAB (Android App Bundle)**.
2. Download the signed `.aab` file (`app-release.aab`).
3. Also capture **at least 2 phone screenshots** (16:9 or 9:16 portrait) directly from the AI Studio preview or your phone showing:
   - Typing Studio with the Myanmar keyboard open
   - Customize / Move Key Positions drag-and-drop editor
   - Theme Gallery or Setup Guide

---

## 3. Store Listing Copy (Copy & Paste)

### Default Language: English (`en-US`)

- **App name** (23 / 30 chars):
  ```
  Kboard - မြန်မာကီးဘုတ်
  ```

- **Short description** (75 / 80 chars):
  ```
  Offline Myanmar Unicode keyboard with drag-and-drop custom keys and emojis.
  ```

- **Full description**:
  ```
  Kboard is a lightweight, 100% offline Myanmar Unicode keyboard built for fast, accurate Burmese and English typing with complete privacy.

  KEY FEATURES
  • Smart Myanmar Unicode Engine — Type naturally in Visual order (ေ+က → ကေ, ြ+မ → မြ) or Phonetic order (က+ေ → ကေ). Auto Order Correction handles common Burmese spelling sequences and automatically selects between ာ and ါ (တ+ာ → တာ, ပ+ာ → ပါ).
  • Custom Key Positions (Drag & Drop) — Touch and drag any Myanmar key onto another key to build your own personalized layout. Paired Shift characters move together automatically, with instant Undo and Reset.
  • Fast Secondary Keys — Hold or double-tap any key to type its top-right shifted character without switching layers.
  • Spacebar Cursor Control — Swipe left or right along the Spacebar to move the text cursor smoothly in any app.
  • Compact Layout & Personalization — Adjust key height (Compact, Standard, Tall), key font size (Small, Medium, Big), haptic vibration strength, dedicated number row, and split layout for tablets and foldables.
  • Offline Clipboard & Pinned Phrases — Paste recent copied text or saved phrases in one tap right from the keyboard, with pin/unpin and automatic skipping of sensitive password clips.
  • Local Word Memory — Automatically remembers your frequently typed Myanmar and English words on-device to personalize offline suggestions, with full control to add, delete, or clear anytime.
  • Built-in Offline Emoji Picker & Word Suggestions — Browse emojis and get fast Myanmar and English completions completely offline.
  • Themes & Auto Dark Mode — Follows system Light/Dark mode automatically or choose Jade Light, Lacquer Dark, Golden Amber, or Pure Minimal.
  • Built-in Typing Studio & Bilingual Guide — Test and practice Myanmar typing right inside the app with English and Burmese settings menus.

  PRIVACY FIRST
  • Zero Android permissions requested (no Internet, no Microphone, no Storage, no Contacts).
  • 100% offline — your keystrokes, clipboard, and saved words never leave your phone.
  • Zero ads and zero trackers.
  ```

- **Release notes (v2.0)**:
  ```
  • Added Offline Clipboard with pinned phrases, one-tap paste, and automatic password-clip exclusion.
  • Added Local Word Memory to learn frequently typed Myanmar and English words strictly on-device.
  • Added touch drag-and-drop Custom Key Positions editor with Undo, Shift preview, and one-tap Reset.
  • Added Small, Medium, and Big key font size options and improved Myanmar Unicode syllable ordering.
  • Compact keyboard layout with zero permissions and 100% offline privacy.
  ```

### Optional Additional Translation: Burmese (`my-MM`)

- **App name**:
  ```
  Kboard - မြန်မာကီးဘုတ်
  ```

- **Short description** (72 / 80 chars):
  ```
  100% Offline မြန်မာ Unicode ကီးဘုတ် — ခလုတ်နေရာ စိတ်ကြိုက်ရွှေ့နိုင်သည်
  ```

- **Full description**:
  ```
  Kboard သည် မြန်ဆန်ပေါ့ပါးပြီး 100% Offline အလုပ်လုပ်သော မြန်မာ Unicode ကီးဘုတ်ဖြစ်ပါသည်။

  အဓိက လုပ်ဆောင်ချက်များ
  • Smart Myanmar Unicode စနစ် — Visual (ေ+က → ကေ၊ ြ+မ → မြ) ဖြစ်စေ Phonetic (က+ေ → ကေ) ဖြစ်စေ ရိုက်နိုင်ပြီး ာ/ါ ကိုလည်း အလိုအလျောက် မှန်ကန်စွာ ပြောင်းလဲပေးပါသည် (တ+ာ → တာ၊ ပ+ာ → ပါ)။
  • ခလုတ်နေရာ စိတ်ကြိုက်ရွှေ့ခြင်း (Drag & Drop) — မြန်မာခလုတ်များကို လက်ဖြင့်ဖိဆွဲ၍ မိမိစိတ်ကြိုက်နေရာသို့ လဲလှယ်စီစဉ်နိုင်ပြီး အချိန်မရွေး မူလအတိုင်း ပြန်ထားနိုင်ပါသည်။
  • Long-Press နှင့် Double-Tap — Shift နှိပ်ရန်မလိုဘဲ ခလုတ်ထောင့်ရှိ ဒုတိယစာလုံးများကို အမြန်ရိုက်နိုင်ပါသည်။
  • Spacebar Cursor — Spacebar ကို ဘယ်/ညာ ပွတ်ဆွဲ၍ Cursor ကို ချောမွေ့စွာ ရွှေ့နိုင်ပါသည်။
  • စိတ်ကြိုက်ချိန်ညှိမှုများ — ခလုတ်အမြင့်၊ ခလုတ်စာလုံးအရွယ်အစား (အသေး/အလတ်/အကြီး)၊ တုန်ခါမှုအား၊ Theme များနှင့် Tablet Split Layout တို့ ပါဝင်ပါသည်။
  • Offline Clipboard နှင့် Pin စာသားများ — Copy ကူးထားသော စာသားများနှင့် Pin မှတ်ထားသော စာသားများကို Keyboard ပေါ်မှ တစ်ချက်တည်း Paste ချနိုင်ပြီး Password စာသားများကို အလိုအလျောက် ချန်လှပ်ပေးပါသည်။
  • Local Word Memory — သင်အသုံးများသော မြန်မာနှင့် English စာလုံးများကို ဖုန်းအတွင်း၌သာ မှတ်သားပြီး အကြံပြုချက်များ ပိုမိုမြန်ဆန်စေပါသည်။
  • Offline Emoji နှင့် စာလုံးအကြံပြုချက် — အင်တာနက်မလိုဘဲ Emoji များနှင့် မြန်မာ/English စာလုံးအကြံပြုချက်များ အသုံးပြုနိုင်ပါသည်။

  လုံခြုံရေးနှင့် Privacy
  • Android Permission တစ်ခုမျှ မတောင်းခံပါ (Internet၊ Microphone၊ Storage မလိုပါ)။
  • 100% Offline ဖြစ်ပြီး ကြော်ငြာနှင့် Tracker များ လုံးဝမပါဝင်ပါ။
  ```

---

## 4. Play Console App Content & Data Safety Answers

| Play Console Section | Exact Answer |
|---|---|
| **App Category** | `Tools` |
| **App Access** | All functionality is available without special access (no login required) |
| **Ads** | **No**, my app does not contain ads |
| **Content Rating (IARC)** | Utility / Productivity / Tools → answer **No** to violence, sexuality, gambling, user-generated sharing, location sharing → rated **Everyone / PEGI 3** |
| **Target Audience** | 13+ (or 18+ if you want to skip Families Policy review; recommended: **18 and over** or **13–15, 16–17, 18+**) |
| **News Apps** | No |
| **Government Apps** | No |
| **Financial Features** | My app doesn't provide any financial features |
| **Health Features** | My app does not have any health features |
| **Data Safety → Collect or share user data?** | **No** (Kboard has zero network permission and collects/shares no user data) |
| **Privacy Policy URL** | Public HTTPS link to your hosted `privacy-policy.html` |
| **Developer Contact Email** | `pyawpyawnaykyaykwel@gmail.com` |

---

## 5. Final Upload Steps in Google Play Console

1. Create your app in **Google Play Console** (`Kboard - မြန်မာကီးဘုတ်`, App, Free).
2. Host `play-store/privacy-policy.html` (e.g., push to a public GitHub repo → Settings → Pages → copy the `https://<user>.github.io/.../privacy-policy.html` URL).
3. Complete **App content** (Privacy Policy, Ads, App Access, Content Rating, Target Audience, Data Safety) using the table above.
4. Complete **Main store listing** using the text above, `play-store/app_icon_512x512.png`, `play-store/feature_graphic_1024x500.png`, and 2+ phone screenshots.
5. Go to **Testing → Closed testing** (required for new personal Play accounts: 12 testers opted in for 14 days) or **Production**, upload your exported signed `.aab`, paste the v2.0 release notes, and click **Send changes for review**.
