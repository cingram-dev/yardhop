# Closed Testing & Launch Operations Playbook: YardHop

## 1. Live Public Infrastructure Endpoints
- **Landing Page:** https://garage-sales-3202d.web.app
- **Privacy Policy (Store Mandatory):** https://garage-sales-3202d.web.app/privacy
- **Terms of Service:** https://garage-sales-3202d.web.app/terms
- **Google Play Smart Redirect:** https://garage-sales-3202d.web.app/play &rarr; redirects to `https://play.google.com/apps/testing/com.ingram.yardhop`
- **Apple TestFlight Smart Redirect:** https://garage-sales-3202d.web.app/ios &rarr; redirects to `https://testflight.apple.com/join/yardhop`

---

## 2. Google Play 20-Tester Closed Testing Protocol

Since November 13, 2023, Google requires personal developer accounts to test with **at least 20 testers opted-in for at least 14 days continuously** before applying for production access.

### Checklist in Google Play Console:
1. Go to **Release** &rarr; **Testing** &rarr; **Closed testing**.
2. Click **Create track** (or select the active Alpha/Closed track).
3. Under **Testers** tab:
   - Select your email list of at least 20 testers.
   - **Crucial:** Ensure the checkbox next to your email list is checked and click **Save**.
4. In the **Releases** tab:
   - Create a release and upload your AAB (bundle).
   - Ensure the release rollout status is set to **100% rollout** (Status: **Available to testers**). If it is "Draft" or "In review", testers will see *"App not available / make sure you've been invited"*.
5. Share the opt-in link: **https://garage-sales-3202d.web.app/play**.

---

## 3. Tester Invitation & Announcement Template

Use this message to recruit neighbors, friends, and beta testers:

```text
Subject: Be the first to try YardHop: Neighborhood Garage Sale Finder! 🏡✨

Hey everyone!

I've been working on a new mobile app called YardHop that makes weekend garage sales, estate sales, and neighborhood yard hopping effortless. 

With YardHop, you can:
🗺️ View live neighborhood map pins with price tags and opening hours
⚡ Post your own garage sale in 60 seconds (with photos, cash/Venmo badges)
🚗 Plan turn-by-turn Saturday morning "Hop Routes" with real-time ETAs

We are kicking off our Google Play Closed Beta & iOS TestFlight this week!

👉 Join the beta here:
Android / Google Play: https://garage-sales-3202d.web.app/play
iOS TestFlight: https://garage-sales-3202d.web.app/ios

Please keep the app installed for at least 14 days and let me know your thoughts or any bugs you find. Thank you for helping bring YardHop to our neighborhoods!
```

---

## 4. Firebase Storage Quick Setup
Cloud Firestore rules are deployed. To complete Cloud Storage initialization:
1. Open https://console.firebase.google.com/project/garage-sales-3202d/storage
2. Click **Get Started** &rarr; Select default bucket location (`us-central1`).
3. Deploy storage rules from terminal:
   ```powershell
   cd c:\Users\chr1s\Apps\yardhop
   firebase.cmd deploy --only storage
   ```
