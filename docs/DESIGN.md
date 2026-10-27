# 🎨 Design System & UI/UX Guidelines — StepFlux

**Design Aesthetic:** Stitch Scandinavian Minimalist & Cockpit HUD Architecture  
**Target Resolution:** Mobile First (360dp – 430dp viewport width, 20:9 aspect ratio standard, max 430px)  
**Tone & Mood:** Energetic, Motivating, Premium, Clean, Trustworthy  

---

## 1. Color Palette & Tokens (Stitch Design System)

StepFlux features three harmonized visual themes:
1. **Stitch Scandinavian Theme** (Dashboard): Clean pastel mint backgrounds (`#EEF8F2`), deep forest obsidian (`#0B1914`), vibrant electric lime (`#22C55E`), and emerald mint (`#10B981`).
2. **Stitch Cockpit HUD Theme** (Live Map): High-contrast frosted glass capsules, glowing emerald route lines, ambient ping indicators, and gold coin pickup tokens (`#F59E0B`).
3. **Stitch Speedometer Stage Theme** (Wallet & Rewards): Space Grotesk + DM Sans + Space Mono typography, Concentric SVG Arc Rings (`#84CC16`, `#3CD096`), Stride Telemetry Pods, perforated pass tickets, and clean sport ledger empty state.

```
[#22C55E] Stitch Electric Lime (Primary Active / Pace Glow)
[#10B981] Stitch Emerald Mint (Core Accents / Directional Heading)
[#059669] Stitch Deep Emerald (Telemetry Units)
[#0B1914] Deep Forest Obsidian (Primary Headings / Dark HUD Accents)
[#EEF8F2] Soft Mint Vector Canvas (Background Base)
[#F59E0B] FLUX Coin Gold (Coin Drops / Rewards)
[#D97706] FLUX Coin Amber (Border & Shadow)
[#0EA5E9] Cyan Checkpoint (Milestone Markers)
[#FFFFFF] Pure White Glass (Frosted Cockpit Pods)
[#64748B] Slate Grey (Muted Secondary / Captions)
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

### D. Reward Store Item Cards (Stitch Kinetic Pulse)
- **Modal Surface**: Deep obsidian glassmorphism (`background: rgba(3, 20, 39, 0.95)`, `backdrop-filter: blur(24px)`).
- **Brand Logos**: Authentic vector SVGs (`wallet_rewards/icons/`) for Google Play, Amazon Pay, Flipkart, Myntra, AJIO, INOX, Domino's, Prime, and boAt on dark square backdrops with subtle borders.
- **Card Styling**: High-contrast dark cards (`#0b1626` / `#0f1f38`) with 1px luminous border (`rgba(255, 255, 255, 0.08)` to `rgba(202, 243, 0, 0.3)` on hover/focus).
- **Pricing & Denominations**: Pure white text (`#ffffff !important`) for denomination amounts (`₹10`, `₹50`, `₹100`, etc.) to prevent light-mode color bleeding.
- **SFX Badges**: Pill badge with lightning glyph and glowing neon lime accent (`⚡ 1,000 SFX`).
- **Step Indicators**: Sleek numbered circular badges (`1`, `2`) avoiding unreliable font glyph ligatures.

---

## 4. Micro-Interactions & Haptic Guidelines

1. **Tap Feedback:** All interactive buttons must have active spring compression (`scale(0.95)`).
2. **Coin Animation:** Numbers count up using easing counters (`requestAnimationFrame`) when new earnings are saved.
3. **Confetti Celebration:** Full-screen canvas confetti burst upon milestone claims and successful gift card redemptions.
4. **Vibration Haptics:** Triggered via `WebAppInterface.vibrate(50)` on milestone claim and GPS start/stop.
