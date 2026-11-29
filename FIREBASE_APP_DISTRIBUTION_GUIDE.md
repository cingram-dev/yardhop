# Automated Firebase App Distribution Guide: YardHop

This guide outlines how builds are automatically published to **Firebase App Distribution** whenever changes are made.

---

## 1. Project & App Configuration
* **Firebase Project ID:** `garage-sales-3202d`
* **Project Number:** `875983604396`
* **Android Package Name:** `com.ingram.yardhop`
* **Firebase Android App ID:** `1:875983604396:android:0fb44710638bef7895ad09`
* **Google Services Config:** Located at [androidApp/google-services.json](file:///c:/Users/chr1s/Apps/yardhop/androidApp/google-services.json)
* **Default Tester Group:** `beta-testers`
* **Firebase Console:** [https://console.firebase.google.com/project/garage-sales-3202d/appdistribution](https://console.firebase.google.com/project/garage-sales-3202d/appdistribution)

---

## 2. Automated Distribution Methods

### Method A: GitHub Actions (Continuous Integration on Git Push)
Whenever code is committed and pushed to `main`, `master`, or `release/**`, GitHub Actions automatically compiles the APK and distributes it to your testers.

* **Workflow File:** [.github/workflows/firebase-app-distribution.yml](file:///c:/Users/chr1s/Apps/yardhop/.github/workflows/firebase-app-distribution.yml)
* **Automated Release Notes:** Pulls the latest commit message and author automatically so testers see what changed.
* **Required GitHub Secrets (in Repo Settings &rarr; Secrets and Variables &rarr; Actions):**
  1. `FIREBASE_APP_ID`: `1:875983604396:android:0fb44710638bef7895ad09` (configured as default in workflow).
  2. `FIREBASE_SERVICE_ACCOUNT_CREDENTIAL`: Service account JSON key with *Firebase App Distribution Admin* role (Recommended), **OR**:
  3. `FIREBASE_TOKEN`: Firebase CI token generated via `firebase login:ci`.

---

### Method B: One-Command Local Distribution
You can build and distribute directly from your terminal using the PowerShell pipeline:

```powershell
# From the yardhop root directory:
powershell -ExecutionPolicy Bypass -File scripts/distribute-app.ps1
```

**Options:**
```powershell
# Distribute release variant with custom notes:
powershell -File scripts/distribute-app.ps1 -BuildType release -ReleaseNotes "Added live AdMob banner & route fixes"

# Distribute existing APK without rebuilding:
powershell -File scripts/distribute-app.ps1 -SkipBuild
```

---

### Method C: Automatic Distribution on Local Git Commit (Post-Commit Hook)
If you want every local git commit to automatically trigger a build and distribute without manual intervention:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/git-hooks/setup-git-hooks.ps1
```
* Once installed, running `git commit -m "Your feature"` will automatically compile and distribute the build to your `beta-testers` group.

---

## 3. Managing Testers and Groups

### Adding Testers via CLI
```powershell
# Add a single tester to the beta-testers group:
firebase appdistribution:testers:add tester@example.com --group-alias beta-testers --project garage-sales-3202d

# Add multiple testers from a text file:
firebase appdistribution:testers:add --file testers.txt --group-alias beta-testers --project garage-sales-3202d
```

### Adding Testers in Firebase Console
1. Open [Firebase App Distribution Testers](https://console.firebase.google.com/project/garage-sales-3202d/appdistribution/testers).
2. Create group: **`beta-testers`**.
3. Add tester email addresses.
4. Testers receive an email invitation to download the **Firebase App Tester** app and get real-time over-the-air build notifications whenever a build is distributed!
