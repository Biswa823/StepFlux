# ⚡ StepFlux — Web Admin Command Center

Standalone, secure, and real-time operations dashboard for StepFlux administrators.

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

### Option C: Direct File Open
Double click `index.html` to open directly in Google Chrome, Microsoft Edge, or any modern browser.

---

## 🔐 Authentication & Access Control

Admin access is strictly gated via two layers:

1. **Google Sign-In**:
   - Authorized Admin Email: `admin@example.com`
   - Authorized Admin UID: `YOUR_ADMIN_FIREBASE_UID`
   - Any non-admin account is immediately rejected by Firebase rules and client gate.

2. **Master Security Passcode**:
   - Fallback Passcode: `000000`
   - Used for quick local access or testing when OAuth domain redirect is not pre-whitelisted.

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
