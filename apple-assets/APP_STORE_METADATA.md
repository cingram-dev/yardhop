# Apple App Store Listing & Review Metadata: YardHop

## 1. App Store Product Information

**App Name (30 chars max):**  
YardHop: Garage Sale Finder (28 chars)

**Subtitle (30 chars max):**  
Map Sales & Plan Hop Routes (27 chars)

**Primary Category:** Lifestyle  
**Secondary Category:** Shopping  

**Promotional Text (170 chars max):**  
Discover hidden garage sales, estate sales, and neighborhood yard sales on a live map. Post your sale in 60 seconds and optimize weekend driving routes!

**Keywords (100 chars max):**  
garage sales,yard sale,estate sale,flea market,thrift,treasure hunt,local sales,route planner,moving

**Support URL:** https://garage-sales-3202d.web.app  
**Marketing URL:** https://garage-sales-3202d.web.app  
**Privacy Policy URL:** https://garage-sales-3202d.web.app/privacy  

---

## 2. App Review & Section 5.1.1 Compliance

### Demo Account for Reviewers
- **Email:** `apple-reviewer@yardhop.app`
- **Password:** `YardHopDemo2026!`
- **Demo Content:** Pre-populated with active garage sales and simulated Hop Route tour in Sunnyvale.

### Section 5.1.1 (Data Collection and Storage) Justification
1. **Advertising & Tracking Transparency:** YardHop integrates the Google Mobile Ads SDK (AdMob) to display non-intrusive banner and interstitial advertisements. On iOS 14.5+, tracking authorization (`AppTrackingTransparency`) is requested before accessing the IDFA. Users who decline tracking receive contextual, non-personalized ads.
2. **Location Services:** Requested *While Using the App* (`NSLocationWhenInUseUsageDescription`) solely to center the community map on the user's neighborhood and calculate travel time for hop routes.
3. **Camera & Photo Library:** Requested (`NSCameraUsageDescription`, `NSPhotoLibraryUsageDescription`) strictly when hosts create or edit a garage sale listing to showcase items.
4. **Account Deletion:** In-app button provided in Settings &rarr; Account &rarr; "Delete Account & All Listings" satisfying Apple Guideline 5.1.1(v).
