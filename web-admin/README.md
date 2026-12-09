# ⚡ StepFlux — Web Admin Command Center

Standalone, secure, and real-time operations dashboard for StepFlux administrators.

---

## ⚙️ Local Setup

1. Copy `firebase-config.example.js` to `firebase-config.js` in the `web-admin/` directory:
   ```bash
   cp firebase-config.example.js firebase-config.js
   ```
2. Populate your Firebase Web App credentials and authorized administrator SHA-256 email signatures (`firebase-config.js` is gitignored).

---

## 🚀 How to Run the Web Admin Dashboard

### Option A: 1-Click Python Server (Recommended)
Open a terminal in the `StepFlux/web-admin/` folder and run:
```bash
python server.py
```
This starts a local server on `http://localhost:5050` and automatically opens your browser.

### Option B: Node.js / NPX Serve
```bash
npx serve web-admin -p 5050
```

---

## 🔐 Authentication & Access Control

Admin access is strictly gated via **Firebase Authentication & Cloud Firestore Security Rules**:

1. **Google Sign-In**:
   - Only the authenticated Administrator Google account is granted access.
   - Any non-admin account is rejected at the Firestore server layer (`permission-denied`).
   - Zero credentials, passwords, or emails are stored or hardcoded in frontend client code.

---

## 🎯 Features Included

- **⚡ Live Redemptions Management:**
  - View real-time pending voucher claims from walkers.
  - Input Gift Card Voucher Code & PIN.
  - 1-click **Approve & Fulfill** with automatic timestamping and user delivery.
  - 1-click **Reject & Refund** with automatic SFX Coin return to the user's wallet.
- **📜 Complete Audit Log:**
  - Searchable list of all redemptions by user email or reward name.
  - Export full audit data to CSV for financial accounting.
- **👥 User Database & Balance Controls:**
  - View registered athletes, wallet balances, step counts, and active daily streaks.
  - Manual credit adjustments for support tickets.
- **📊 Realtime KPI Counters:**
  - Pending Claims, Fulfilled Claims, Total Registered Walkers, Total Walks Logged.
