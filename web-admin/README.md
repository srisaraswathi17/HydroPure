# HydroPure Web Admin Panel (Vercel)

Real-time web admin dashboard connected directly to your **HydroPure** Firestore database (`gen-lang-client-0690248993` / `ai-studio-android-aquapure-42d55681-2d60-4d0f-9f55-847a58bfbd26`).

## Deploy to Vercel in 3 Steps

1. **Get your Firebase Web App config (once):**
   - Open [Firebase Console → Project Settings](https://console.firebase.google.com/project/gen-lang-client-0690248993/settings/general).
   - Under **Your apps**, click **`</>` (Add Web app)**, name it `HydroPure Web Admin`, and copy `apiKey`, `authDomain`, and `appId`.
   - Paste those three values into `web-admin/config.js` *(or leave blank and enter them in the browser form when the site opens)*.
2. **Deploy on Vercel:**
   - Push this repo to GitHub.
   - Go to [vercel.com/new](https://vercel.com/new) → import your **`HydroPure`** repo.
   - Set **Root Directory** to **`web-admin`**, Framework Preset to **Other**, and click **Deploy**.
3. **Allow Google Sign-In from your Vercel URL:**
   - Open **Firebase Console → Authentication → Settings → Authorized domains → Add domain**.
   - Paste your deployed Vercel hostname (for example `hydropure-admin.vercel.app`).

Open your Vercel URL, sign in with **`srisaraswathi717@gmail.com`**, and manage live **Orders** (full copyable Firestore IDs), **Dealer Approvals**, and **Service Desk** side-by-side with the Android app!
