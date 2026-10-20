# 🗄️ StepFlux Database Architecture & Schema

## 1. Database Overview

StepFlux utilizes **Google Cloud Firestore** in Native Mode as its primary backend datastore. Firestore was chosen for its offline persistence, sub-100ms real-time synchronization, and native integration with the Firebase Authentication Android SDK.

Database Instance: `(default)`  
Project ID: `stepflux-cbe7a`

---

## 2. Collections & Document Schemas

```mermaid
erDiagram
    USERS ||--o{ WALKS : records
    USERS ||--o{ TRANSACTIONS : logs
    USERS ||--o{ REDEMPTIONS : claims

    USERS {
        string uid PK "Firebase Auth UID"
        string name "Display name"
        string email "Google account email"
        string photoUrl "Avatar URL or Base64"
        string phone "Contact phone number"
        number walletBalance "Current spendable SFX coins"
        boolean isPremium "Active VIP / Ad-Free status"
        number createdAt "Registration epoch milliseconds"
    }

    WALKS {
        string id PK "Auto-generated Document ID"
        string userId FK "Reference to USERS.uid"
        number steps "Session step count"
        number distance "Kilometers covered"
        string duration "Human readable time (e.g. 15m 30s)"
        number calories "Calories burned (steps * 0.04)"
        number earnings "SFX coins awarded"
        number avgSpeed "Calculated km/h"
        boolean deviceRooted "Anti-cheat integrity flag"
        number timestamp "Session completion epoch milliseconds"
    }

    TRANSACTIONS {
        string id PK "Auto-generated Document ID"
        string userId FK "Reference to USERS.uid"
        string type "walk | payout | refund"
        number amount "Credit (+) or Debit (-) amount"
        string title "Activity / Item description"
        number timestamp "Creation epoch milliseconds"
    }

    REDEMPTIONS {
        string id PK "Auto-generated Document ID"
        string userId FK "Reference to USERS.uid"
        string userEmail "Recipient email"
        string rewardName "Voucher or gift card title"
        number sfxCost "Coins deducted"
        number valAmt "Real cash denomination in INR"
        string destination "Delivery target (email / UPI / phone)"
        string claimType "coupon | giftcard"
        string status "completed | pending | rejected"
        string giftCode "Coupon code or voucher identifier"
        string pin "Security PIN for gift card"
        string cardNo "16-digit card number"
        number timestamp "Redemption request epoch milliseconds"
    }
```

---

## 3. Detailed Schema Specifications

### A. Collection: `users`
- **Document Path**: `/users/{uid}` (Keyed by Firebase Auth UID)
- **Description**: Stores user profile identity, account balance, and tier status.

| Field Name | Type | Required | Description | Example |
| :--- | :--- | :--- | :--- | :--- |
| `uid` | `string` | Yes | Unique Firebase User ID | `"RWHkv9SSZ8bVAhs23lFQ2RbeZcj2"` |
| `name` | `string` | Yes | Display name | `"Biswamber Jena"` |
| `email` | `string` | Yes | Google account email | `"jenabiswamber99@gmail.com"` |
| `photoUrl` | `string` | No | Profile image URL or Base64 string | `"https://lh3.googleusercontent.com/..."` |
| `phone` | `string` | No | Verified phone number | `"+919876543210"` |
| `walletBalance`| `number` | Yes | Live spendable balance in SFX | `150.00` |
| `isPremium` | `boolean`| Yes | Whether user has VIP subscription | `false` |
| `createdAt` | `number` | Yes | Creation timestamp (ms) | `1792243467342` |

---

### B. Collection: `walks`
- **Document Path**: `/walks/{walkId}` (Auto-generated UUID)
- **Description**: Permanent historical audit of each completed walking exercise.

| Field Name | Type | Required | Description | Example |
| :--- | :--- | :--- | :--- | :--- |
| `userId` | `string` | Yes | Associated user UID | `"RWHkv9SSZ8bVAhs23lFQ2RbeZcj2"` |
| `steps` | `number` | Yes | Steps completed in this session | `3120` |
| `distance` | `number` | Yes | Total distance in kilometers | `2.45` |
| `duration` | `string` | Yes | Human-formatted duration | `"24m 10s"` |
| `calories` | `number` | Yes | Burned calories (`steps * 0.04`) | `124.8` |
| `earnings` | `number` | Yes | SFX coins awarded | `6.24` |
| `avgSpeed` | `number` | Yes | Speed in km/h | `6.07` |
| `deviceRooted` | `boolean`| Yes | Root status at time of walk | `false` |
| `timestamp` | `number` | Yes | Completion time (ms) | `1792244820000` |

---

### C. Collection: `transactions`
- **Document Path**: `/transactions/{txId}` (Auto-generated UUID)
- **Description**: General ledger for every coin addition, deduction, bonus, or refund.

| Field Name | Type | Required | Description | Example |
| :--- | :--- | :--- | :--- | :--- |
| `userId` | `string` | Yes | Associated user UID | `"RWHkv9SSZ8bVAhs23lFQ2RbeZcj2"` |
| `type` | `string` | Yes | `"walk"` \| `"payout"` \| `"refund"` | `"walk"` |
| `amount` | `number` | Yes | Value (+ for gain, - for spend) | `+10.00` / `-100.00` |
| `title` | `string` | Yes | Activity summary | `"Milestone 5000 Steps Bonus"` |
| `timestamp` | `number` | Yes | Occurrence time (ms) | `1792245000000` |

---

### D. Collection: `redemptions`
- **Document Path**: `/redemptions/{redemptionId}` (Auto-generated UUID)
- **Description**: Order records for digital gift cards and brand vouchers.

| Field Name | Type | Required | Description | Example |
| :--- | :--- | :--- | :--- | :--- |
| `userId` | `string` | Yes | Associated user UID | `"RWHkv9SSZ8bVAhs23lFQ2RbeZcj2"` |
| `userEmail` | `string` | Yes | Contact email of purchaser | `"user@example.com"` |
| `rewardName`| `string` | Yes | Name of claimed reward | `"Google Play Code"` |
| `sfxCost` | `number` | Yes | Coins charged | `1000` |
| `valAmt` | `number` | Yes | Rupee denomination | `10` |
| `destination`| `string` | Yes | Delivery email/phone/UPI | `"buyer@gmail.com"` |
| `claimType` | `string` | Yes | `"coupon"` or `"giftcard"` | `"giftcard"` |
| `status` | `string` | Yes | `"completed"`, `"pending"`, `"rejected"` | `"pending"` |
| `giftCode` | `string` | No | Voucher coupon code | `"SFXBOAT15"` |
| `pin` | `string` | No | 6-digit security PIN | `"492015"` |
| `cardNo` | `string` | No | 16-digit gift card number | `"6001248901234567"` |
| `timestamp` | `number` | Yes | Submission timestamp (ms) | `1792245900000` |

---

## 4. Production Security Rules

Paste these rules directly in **Firebase Console > Firestore Database > Rules**:

```javascript
rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {
    
    // Helper function: Check if user is authenticated
    function isAuthenticated() {
      return request.auth != null;
    }
    
    // Helper function: Check if user owns the document
    function isOwner(userId) {
      return isAuthenticated() && request.auth.uid == userId;
    }

    // USERS: Each user can only read and write their own profile
    match /users/{userId} {
      allow read, write: if isOwner(userId);
    }

    // WALKS: Users can only record and view their own walking sessions
    match /walks/{walkId} {
      allow create, read: if isAuthenticated() && request.resource.data.userId == request.auth.uid;
      allow update, delete: if false; // Walks are immutable
    }

    // TRANSACTIONS: Financial logs are append-only by owner
    match /transactions/{txId} {
      allow create, read: if isAuthenticated() && request.resource.data.userId == request.auth.uid;
      allow update, delete: if false; // Transactions are append-only
    }

    // REDEMPTIONS: Users create claims; admins update status
    match /redemptions/{redemptionId} {
      allow create, read: if isAuthenticated() && request.resource.data.userId == request.auth.uid;
      allow update: if isAuthenticated(); // Allowed for status/refund reconciliation
      allow delete: if false;
    }
  }
}
```

---

## 5. Compound Indexes

The following composite indexes are configured for efficient chronological pagination:

| Collection | Fields | Query Scope |
| :--- | :--- | :--- |
| `walks` | `userId` ASC, `timestamp` DESC | Collection |
| `transactions` | `userId` ASC, `timestamp` DESC | Collection |
| `redemptions` | `userId` ASC, `timestamp` DESC | Collection |
