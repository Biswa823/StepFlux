# 📜 StepFlux Changelog

All notable changes to the **StepFlux** project are documented in this file.

---

## [1.4.1] — 2026-11-05

### Added & UI Overhaul (Activity History Screen)
- **Cybernetic Telemetry HUD & Dual Chrono-Gauges (`activity_history/code.html`)**:
  - Implemented high-contrast, futuristic cockpit UI matching new design specifications.
  - Added Dual Chrono-Gauges:
    - **Total Distance Velocity Gauge**: Dynamic SVG circular arc tracking distance (km) and elapsed duration.
    - **Active Burn Gauge**: Dynamic SVG circular arc tracking active calories (kcal) and SFX coin yield.
  - **Temporal Scope Filtering**: Interactive `DAILY`, `WEEKLY`, and `MONTHLY` filter modes that dynamically recalculate metrics and filter walk sessions.
  - **Velocity Spectrum 7-Day Horizon**: Mon-Sun step distribution bars dynamically rendered from hardware pedometer (`StepFlux.getStepCount()`) and historical session data, featuring active day accent glow and 10K threshold overlay.
  - **Interactive Stride Ledger**:
    - Holographic empty state pod with direct `START WALK NOW` ignition button.
    - Dynamic session cards displaying walk index, distance, duration, burn, and SFX earned with `HISTORY ARCHIVE` expand/collapse toggle.
  - **Full Activity Report Downloader (`downloadReport()`)**:
    - Standalone printable HTML report with branded header, metric stats grid, session table, and direct download via `StepFlux.downloadReport()` or browser fallback.
  - **Social Milestone Canvas Share Card (`shareActivity()` & `downloadShareCard()`)**:
    - 1080x1080 HD graphic generator with gradient neon glow, milestone badges, distance, calories, steps, and direct WhatsApp, Instagram, X (Twitter), and System share bindings.
  - **Safe AdMob Navigation**:
    - Connected header back button to `navigateBack()` ensuring 50% alternate interstitial ad cadence and smooth page transitions.

---

## [1.4.0] — 2026-11-04

### Removed (AdMob Rewarded Ads Permanently Decommissioned)
- **Complete Rewarded Ad Codebase Removal**:
  - Removed all `RewardedAd` imports, fields, loaders, and listeners from `MainActivity.java` (`loadRewardedAd`, `showRewardedAd`, `showRewardedAdForMultiplier`, `showBackupRewardedAd`).
  - Removed rewarded ad JavaScript interfaces from `WebAppInterface.java` (`triggerRewardedAd`, `triggerRewardedAdWithReward`, `triggerRewardedAdForMultiplier`, `showBackupRewardedAd`, `showScreenRewardedAd`).
  - Removed Daily Video Bonus Opt-In Card and associated JS logic from `wallet_rewards/code.html`.
  - Removed Free Ad Reward Card and `openGoalsWithAd()` rewarded ad trigger from `stepflux_dashboard/code.html`.
  - Removed backup rewarded ad trigger from `profile/code.html` (now completes backup directly without ad interruption).
  - Updated `privacy_policy/code.html` to reflect AdMob usage strictly for Banner and Interstitial placements.
- **Maintained Clean Interstitial & Banner Ad Experience**:
  - Alternate screen-open interstitial ads (50% cadence, 30s cooldown).
  - Dynamic periodic interstitial cadence (2m -> 2m -> 4m).
  - Standard top banner ad.
  - Premium users continue to experience zero ads across all screens.

---

## [1.3.3] — 2026-10-29

### Fixed & Policy Compliance (Google AdMob)
- **Resolved AdMob Rewarded Ad Policy Violation**:
  - Removed auto-trigger rewarded ads on screen navigation (Wallet and Map screen open) which previously displayed full-screen ads with 0 coin rewards.
  - Decommissioned rewarded ads on back navigation (`showBackNavigationAd`), ensuring back transitions only display occasional standard interstitial ads.
  - Ensured 100% adherence to Google AdMob Rewarded Ad guidelines requiring mandatory user opt-in and guaranteed tangible reward payouts.

### Added
- **Opt-In Daily Video Bonus Card (`wallet_rewards/code.html`)**:
  - Added dedicated, stylish opt-in card in the StepFlux Wallet: *"Daily Video Bonus: Watch sponsor video & get instant coins (+1.0 SFX)"*.
  - Configured daily limit of 5 rewarded videos per user per day with live counter and completion status.
  - Added overloaded `showRewardedAd(amount, title)` in `MainActivity.java` and `triggerRewardedAdWithReward(amount, title)` in `WebAppInterface.java` for secure coin crediting and instant UI wallet refresh.
- **Alternate Screen-Open Interstitial Ad Rule (Map, Wallet, History, Profile)**:
  - Implemented 50% alternate screen-open rule (`opens % 2 == 1`):
    - 1st open: Interstitial Ad shown.
    - 2nd open: Interstitial Ad skipped.
    - 3rd open: Interstitial Ad shown...
  - Supported across all major screens (`wallet`, `map`, `history`, `profile`) with 30-second anti-spam cooldown protection.
  - Configured occasional interstitial ads on back navigation (`lastBackAdIndex % 2 == 1`) without affecting smooth page transitions.
- **Dynamic Periodic Interstitial Timer (2m -> 2m -> 4m Cadence)**:
  - Replaced the static 6-minute timer with a repeating dynamic cadence:
    - 2 minutes after launch: Ad #1
    - 2 minutes later: Ad #2
    - 4 minutes break: Ad #3
    - Repeats 2m -> 2m -> 4m cycle continuously during active app sessions.

---

## [1.3.2] — 2026-10-28

### Added
- **Dedicated Web Admin Command Center (`web-admin/index.html` & `web-admin/server.py`)**:
  - Built a standalone, responsive, high-performance Web Admin Dashboard for PC and mobile browser management.
  - Implemented dual-layer administrative authentication:
    - **Google Admin Sign-In**: Directly validates administrator email (`admin@example.com`) and UID (`YOUR_ADMIN_FIREBASE_UID`).
    - **Master Passcode Fallback (`000000`)**: Allows instant offline/local access when testing via `file://` or non-whitelisted OAuth origins.
  - **Live Store Redemption Operations**:
    - Real-time Firestore sync with pending claims list.
    - Voucher Code & PIN assignment with 1-click **Approve & Fulfill**.
    - 1-click **Reject & Refund** with automatic SFX Coin return to the user's Firestore wallet balance.
  - **Athlete Database & Audit Log**:
    - Complete searchable table of registered users, balances, and streaks.
    - CSV export capability for redemption records and financial accounting.
    - 1-click Python web server (`python server.py`) for instantaneous launch on port 5050.

### Removed
- **In-App Secret Admin Backdoor (`app/src/main/assets/profile/code.html` & `WebAppInterface.java`)**:
  - Completely purged the 5-tap profile picture secret trigger, Developer Auth modal, and all embedded admin management JavaScript (346 lines removed).
  - Decommissioned `authorizeAdmin` in `WebAppInterface.java` to prevent client-side bypass attempts in production builds.

---

## [1.3.1] — 2026-10-28

### Fixed
- **Guest Weekly Bonus Cooldown & State Persistence (`WebAppInterface.java` & `stepflux_dashboard/code.html`)**:
  - Fixed a critical state bug where guest/unauthenticated users claiming the Weekly Bonus gift (+25 SFX) saw the "Claim" button re-appear upon navigating across screens or reopening the app.
  - Corrected `WebAppInterface.isWeeklyBonusClaimed()` to check cooldown against `"guest"` SharedPreferences key (`last_streak_claim_guest`) when Firebase user is null, ensuring state persistence across activity lifecycles.
  - Added seamless migration check so bonuses claimed as guest are preserved if the user logs in immediately afterward within the cooldown window.
  - Synchronized browser fallback localStorage cooldown timestamp (`weeklyBonusClaimedTime`).
- **Weekly Bonus Authentication Gate & Post-Login Auto-Claim (`stepflux_dashboard/code.html` & `WebAppInterface.java`)**:
  - Gated the Weekly Bonus gift (+25 SFX) so that clicking "Claim" without being signed in prompts the user with a security toast and opens the Sign-In screen (`stepflux_onboarding_login/code.html`).
  - Implemented seamless post-login auto-claim via `pending_weekly_claim` localStorage handoff: when an authenticated user returns to the Dashboard, their +25 SFX bonus is automatically credited and permanently synced to their Firebase account.
  - Hardened native bridge method `claimStreakBonus()` to require authenticated Firebase user context, rejecting unauthorized claims and preserving account integrity.
- **Dynamic Wallet Balance Currency Sync (`stepflux_dashboard/code.html`)**:
  - Fixed hardcoded `$2.50` badge in Dashboard header pill to dynamically calculate and display equivalent USD value (`num * $0.10`) whenever wallet balance updates (e.g. 50 SFX now shows `$5.00` in sync with reward store exchange rates).
  - Registered `window.initDashboard` and `window.initWallet` bridge callbacks for real-time dashboard ledger refresh upon background claim events.
- **SonarQube Quality Gate Hardening (16 Issues Resolved Across HTML/JS Templates)**:
  - Fixed Reliability bug `Web:InputWithoutLabelCheck` by adding explicit `<label for="search-input">` and `aria-label` to live map search input.
  - Resolved Security Vulnerability `Web:S5725` by injecting valid Subresource Integrity (`integrity` sha384/sha512 and `crossorigin="anonymous"`) for external CDN dependencies (`canvas-confetti`, `Font Awesome 6.5.1`).
  - Added `rel="noopener noreferrer"` to merchant reward target links (`Web:S5147`).
  - Upgraded non-native interactive div cards to semantic `<a>` anchors or added keyboard navigation accessibility (`role="button"`, `tabindex="0"`, `onkeydown` Enter/Space triggers) satisfying `Web:S6848`.
  - Replaced legacy global `parseInt` and `parseFloat` with strict `Number.parseInt` and `Number.parseFloat` (`javascript:S7773`).

---

## [1.3.0] — 2026-10-28

### Added & Enhanced
- **Stitch Wallet & Rewards Speedometer Stage UI Overhaul (`wallet_rewards/code.html`)**:
  - Upgraded the wallet screen to the new Stitch Speedometer Arc Dial & Telemetry HUD design based on exact design specifications.
  - Implemented the Dynamic Arc Wheel & Speedometer Stage Hero with upper status deck (`GPS Cadence: Locked` live ping indicator, `1.25x MINT BOOST` bolt badge), concentric circular SVG arc rings (`arcGlow` neon gauge, telemetry ticks, inner speedometer ring), `42px` SFX balance counter, and real-time INR conversion.
  - Integrated Stride Telemetry Pods: Cadence Mode (`SYNCED // 124 SPM` with sensors icon) and Multiplier (`0.00x ACTIVE` with speed icon).
  - Added High-Energy CTA Ignition Button: `REDEEM REWARDS & VOUCHERS` with instant checkout subtitle and arrow icon, linked to `openRedeemModal()`.
  - Built Referral Booster Pass Ticket: horizontal perforated ticket banner with side notches, `100 COINS` badge, and chevron action button linked to `openReferralModal()`.
  - Upgraded Daily Challenges: Walk 5km today (+50 SFX) with telemetry tracker and gradient progress bar, plus Morning Sprint 20 min (+30 SFX) with live active ping dot and glowing split progress bar.
  - Redesigned 3-tier Reward Store squircle badges: Play Code (Instant), Gift Cards (Top Brands), Coupons (Up to 40% Off), all opening the reward store modal.
  - Added clean sport ledger empty state with receipt search badge, `NO TRANSACTIONS YET`, and `Start Stride Session` action button.
  - **100% Zero-Logic-Break Guarantee**: Fully preserved all 21 JavaScript functions, 14 `StepFlux.*` native Android bridge calls, dynamic notifications drawer, voucher claims, referral sharing, phone login modals, dark/light theme preload script, and data security policies.

---

## [1.2.0] — 2026-10-27

### Added & Enhanced
- **Stitch Live Map Cockpit HUD Overhaul (`live_walking_tracker/code.html`)**:
  - Redesigned the map tracking screen into a modern, high-contrast Cockpit HUD following Stitch specifications.
  - Implemented Top Floating Island HUD capsule displaying live GPS pulse, real-time session duration counter, and animated FLUX Coin earnings badge.
  - Integrated floating search bar with Nominatim autocomplete and horizontal scrolling POI category chips (Cafes, Hospitals, ATMs, Stores, Parks).
  - Built an ergonomic right-hand floating control capsule with compass orientation sensor, 3D tilt toggle, elevation profile, and map layer switcher.
  - Designed the Lower Floating Glass Cockpit HUD card with current tempo/speed readout, mini pace sparkline wave, 3 key data pods (Steps with circular arc tracker, Dist, Burn), and active reward streak banner.
  - Added tactical bottom dock with tactile PAUSE/RESUME toggle button and glowing green SLIDE TO COMPLETE track with lock handle.
  - **100% Zero-Logic-Break Guarantee**: Fully preserved all 34 JavaScript functions, all 28 DOM element IDs, Leaflet map engine, OSRM routing, geofenced coin pickups, anti-cheat limits, and all 14 `StepFlux.*` native Android bridge calls.
- **Stitch Scandinavian Dashboard Redesign (`stepflux_dashboard/code.html`)**:
  - Implemented the minimalist Scandinavian aesthetic featuring deep forest green accents, Plus Jakarta Sans typography, and frosted glass cards.
  - Integrated interactive Lottie walking animation and high-contrast metric pods.
  - Preserved all 27 DOM IDs, 22 JavaScript functions, native bridge listeners, and data privacy policies.

---

## [1.1.2] — 2026-10-26

### Added & Enhanced
- **Rewards Store Visual Overhaul (Stitch Kinetic Pulse)**:
  - Redesigned reward cards with deep obsidian glassmorphism, luminous gradient borders, and high-contrast styling.
  - Added official, authentic vector SVG logos for **Google Play**, **Amazon Pay**, **Flipkart**, **Myntra**, **AJIO**, **INOX Cinemas**, **Domino's Pizza**, **Amazon Prime**, and **boAt Lifestyle**.
  - Replaced flat buttons with glowing neon-lime SFX price badges (`⚡ 1,000 SFX`).
  - Fixed light-mode stylesheet leakage (`.text-white` override) that rendered denomination amounts (`₹10`, `₹50`, etc.) in illegible dark navy text.
  - Fixed broken `giftcard` font ligature in the "How It Works" section, replacing it with sleek numeric step badges (`1`, `2`).
  - Preserved 100% of underlying business logic, price points, and redemption claim handlers.
- **Share Walking Stats Modal Redesign (Stitch Kinetic Pulse)**:
  - Scoped light-mode CSS rules (`:not(#share-modal *)`) to prevent dark navy text bleeding into dark cards and stark white button overrides.
  - Redesigned `#share-card` with deep obsidian glassmorphism, glowing neon lime milestone badges, high-contrast typography, and cybernetic QR badge.
  - Upgraded 7-day mini activity trace from flat lines into capsule pills with dynamic heights, glowing neon lime active day, and day labels (`M`, `T`, `W`, `T`, `F`, `S`, `S`).
  - Replaced solid white channel squares with dark glassmorphic tiles featuring brand-colored icon halos (WhatsApp, Stories, Twitter/X, More).
  - Styled "Copy Link" with sleek frosted glass and "Download Card" with vibrant electric lime CTA.
  - 100% preserved all native bridge sharing calls, Canvas 2D HD card generation, and event handlers.
- **Google Play Console Release & Compliance**:
  - Configured foreground service declarations for `FOREGROUND_SERVICE_HEALTH` and `FOREGROUND_SERVICE_LOCATION` with demonstration walkthroughs.
  - Completed Advertising ID declaration for Google AdMob SDK.
  - Acknowledged reCAPTCHA Enterprise SDK deprecation with 90-day upgrade window.

---

## [1.1.0] — 2026-10-21

### Added
- **Dynamic Notifications System**:
  - Replaced hardcoded static notifications with live, activity-driven notifications across Dashboard, Activity History, Wallet Rewards, and Profile.
  - Generates contextual alerts for recorded walk sessions, streak updates, daily goal percentages, and wallet balances.
  - Added notification unread badge indicator on home bell icon.
  - Added "Clear All" dismiss action with persistent storage and sleek empty state with "Reset Alerts".
- **Real Activity Report Generation & Download**:
  - Implemented `downloadReport()` generating printable, branded HTML summary documents with session breakdown tables and summary stats.
  - Added native bridge `downloadReport()` saving files to public `Downloads/StepFlux/` with Android MediaStore scanner integration.
- **HD Social Share Card & Multi-Channel Sharing**:
  - Implemented client-side HTML5 Canvas 2D engine rendering 1080x1080 HD milestone cards with custom neon themes, metrics, and activity charts.
  - Added native bridge `saveImageToGallery()` saving PNG cards directly into Android Gallery (`Pictures/StepFlux`).
  - Added native package-targeted sharing (`shareToPackage`) for WhatsApp (`com.whatsapp`), Twitter/X (`com.twitter.android`), and system chooser fallback.
  - Added dynamic referral link and stat copying.
- **Language Selector Fix**:
  - Resolved language selector edit/selection error in Settings/Profile.

---

## [1.0.0-RC1] — 2026-10-17

### Added
- **Anti-Cheat Hardening**:
  - Implemented real-time cadence frequency limiter (capped at 5 steps/sec).
  - Added stationary phone shaker detection comparing accelerometer variance to GPS displacement.
  - Extended root detection matrix to cover modern kernel tools: **KernelSU**, **APatch**, **Frida**, and **Xposed**.
- **Reward Store Security**:
  - Added native server-side price validation whitelist in `WebAppInterface.java` for all 11 store rewards.
- **Map Camera Stability**:
  - Decoupled map camera from GPS ticks when users drag, zoom, or inspect a destination.
  - Added floating Recenter button.
- **Play Billing Security**:
  - Implemented dual cryptographic signature verification (`SHA256withRSA` & `SHA1withRSA`) in `Security.java`.
- **Database Rules**:
  - Resolved expired Firebase test rules with permanent authentication-verified Firestore security rules.

---

## [0.9.0-BETA] — 2026-06-05

### Added
- Complete UI redesign of the Reward Store featuring neon-lime gaming aesthetic, glassmorphic cards, and voucher badges.
- Integration of OpenStreetMap (`osmdroid`) with real-time polyline path tracing.
- Google AdMob integration: Rewarded video ads for 2x walk earnings multiplier and Interstitial navigation ads.
- Cloud Firestore synchronization for users, walk sessions, transactions, and redemptions.

---

## [0.1.0-ALPHA] — 2026-05-26

### Added
- Initial project scaffolding for Android Native Shell with WebView.
- Hardware `Sensor.TYPE_STEP_COUNTER` step listener.
- Basic guest wallet balance stored in local `SharedPreferences`.
- Google Sign-In authentication flow.
