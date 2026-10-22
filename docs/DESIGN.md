# 🎨 Design System & UI/UX Guidelines — StepFlux

**Design Aesthetic:** Dark Cybernetic High-Tech Fitness with Neon Accents  
**Target Resolution:** Mobile First (360dp – 430dp viewport width, 20:9 aspect ratio standard)  
**Tone & Mood:** Energetic, Motivating, Premium, Trustworthy  

---

## 1. Color Palette & Tokens

StepFlux uses a curated high-contrast dark theme engineered for outdoor visibility and battery longevity on AMOLED displays.

```
[#CAF300] Neon Lime (Primary Active)
[#0D0F14] Deep Void Black (App Background)
[#161A22] Dark Slate Surface (Card Containers)
[#222834] Elevated Surface (Modals, High-Tier Cards)
[#00F0FF] Electric Cyan (GPS Routes / Pace Accents)
[#FF9900] Solar Orange (Streaks / Warnings)
[#EF4444] Crimson Alert (Errors / Rejected Claims)
[#FFFFFF] Pure White (Primary Headings)
[#94A3B8] Slate Grey (Secondary / Captions)
```

### Color Mapping Table:

| Role | Token Name | Hex Code | Purpose |
| :--- | :--- | :--- | :--- |
| **Primary** | `primary-fixed` | `#CAF300` | CTA buttons, active tab pill, step goal progress |
| **Primary Container** | `primary-container` | `#CAF300` | High-impact action badges, current day highlight |
| **Background** | `surface-background` | `#0D0F14` | Global viewport background (AMOLED black) |
| **Card Surface** | `surface-container-low` | `#161A22` | Standard metric cards, transaction feed tiles |
| **Modal Surface** | `surface-container` | `#1C222E` | Dialogs, bottom sheets, navigation dock |
| **Accent / Route** | `accent-cyan` | `#00F0FF` | GPS polyline, speed badges, calibration indicators |
| **Streak / Fire** | `accent-streak` | `#FF9900` | 7-day streak counters, milestone fire icons |
| **Text Primary** | `on-surface` | `#FFFFFF` | Hero numbers, section titles, critical alerts |
| **Text Secondary**| `on-surface-variant`| `#94A3B8` | Subtitles, timestamps, unit labels (km, kcal) |

---

## 2. Typography Hierarchy

Fonts are loaded from Google Fonts: **Outfit** / **Inter** for UI copy, and tabular figures for numerical telemetry.

| Style | Font Family | Size | Weight | Line Height | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Hero Numeric** | Outfit / Inter | 44px–52px | 900 (Black) | 1.0 | Live step counter on Dashboard |
| **Stat Value** | Inter | 22px–28px | 800 (Extrabold) | 1.2 | Wallet balance, distance (km), coins |
| **Title Medium**| Inter | 18px–20px | 700 (Bold) | 1.3 | Card titles, screen headings |
| **Body Bold** | Inter | 14px–15px | 600 (Semibold) | 1.4 | Button labels, list primary text |
| **Body Regular**| Inter | 13px–14px | 400 (Regular) | 1.5 | Explanatory text, descriptions |
| **Micro Caption**| Inter | 10px–11px | 600 (Bold) | 1.2 | Bottom nav labels, tags, badges |

---

## 3. Core Component Library

### A. Live Step Circular Progress Ring
- **Structure:** SVG dual-layer ring (track circle + stroke-dasharray progress indicator).
- **Styling:** Glowing neon lime gradient with drop-shadow filter: `drop-shadow(0 0 16px rgba(202, 243, 0, 0.4))`.
- **Animation:** Smooth CSS transitions on `stroke-dashoffset` (`0.6s cubic-bezier(0.4, 0, 0.2, 1)`).

### B. Glassmorphic Surface Cards
- **Border:** 1px solid `rgba(255, 255, 255, 0.08)`.
- **Background:** Subtle linear gradient from `#1A1F2A` to `#141720`.
- **Radius:** Rounded-2xl (`16px` to `20px`).
- **Inner Shadow:** `inset 0 1px 1px rgba(255, 255, 255, 0.05)`.

### C. Floating Bottom Navigation Dock
- **Design:** Fixed dock with rounded-t-2xl, background `rgba(22, 26, 34, 0.95)` with backdrop-filter blur.
- **Active State:** Rounded-full pill background in `primary-container` with dark contrasting text (`#0D0F14`).
- **Feedback:** Tap micro-animation `active:scale-90 transition-transform duration-150`.

### D. Reward Store Item Cards
- **Icon / Badge:** Centered 3D brand logo or high-definition SVG icon on glowing backdrop.
- **Cost Tag:** Coin icon with bold text (`+50 SFX` or `150 SFX`).
- **Button:** Full-width rounded-xl CTA with hover shimmer and disabled state if balance insufficient.

---

## 4. Micro-Interactions & Haptic Guidelines

1. **Tap Feedback:** All interactive buttons must have active spring compression (`scale(0.95)`).
2. **Coin Animation:** Numbers count up using easing counters (`requestAnimationFrame`) when new earnings are saved.
3. **Confetti Celebration:** Full-screen canvas confetti burst upon milestone claims and successful gift card redemptions.
4. **Vibration Haptics:** Triggered via `WebAppInterface.vibrate(50)` on milestone claim and GPS start/stop.
