---
name: Kinetic Ledger
colors:
  surface: '#0e131d'
  surface-dim: '#0e131d'
  surface-bright: '#343944'
  surface-container-lowest: '#090e18'
  surface-container-low: '#171c25'
  surface-container: '#1b202a'
  surface-container-high: '#252a34'
  surface-container-highest: '#30353f'
  on-surface: '#dee2f0'
  on-surface-variant: '#c5c9ac'
  inverse-surface: '#dee2f0'
  inverse-on-surface: '#2b303b'
  outline: '#8f9378'
  outline-variant: '#444932'
  surface-tint: '#b0d500'
  primary: '#ffffff'
  on-primary: '#2a3400'
  primary-container: '#caf300'
  on-primary-container: '#596c00'
  inverse-primary: '#536600'
  secondary: '#c3c6cf'
  on-secondary: '#2d3137'
  secondary-container: '#454950'
  on-secondary-container: '#b5b8c1'
  tertiary: '#ffffff'
  on-tertiary: '#3e2e00'
  tertiary-container: '#ffdf94'
  on-tertiary-container: '#7d6000'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#caf300'
  primary-fixed-dim: '#b0d500'
  on-primary-fixed: '#171e00'
  on-primary-fixed-variant: '#3e4c00'
  secondary-fixed: '#dfe2eb'
  secondary-fixed-dim: '#c3c6cf'
  on-secondary-fixed: '#181c22'
  on-secondary-fixed-variant: '#43474e'
  tertiary-fixed: '#ffdf94'
  tertiary-fixed-dim: '#f5bf00'
  on-tertiary-fixed: '#251a00'
  on-tertiary-fixed-variant: '#594400'
  background: '#0e131d'
  on-background: '#dee2f0'
  surface-variant: '#30353f'
typography:
  display-lg:
    fontFamily: Montserrat
    fontSize: 48px
    fontWeight: '800'
    lineHeight: 52px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Montserrat
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
  headline-lg-mobile:
    fontFamily: Montserrat
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 34px
  headline-md:
    fontFamily: Montserrat
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
  body-lg:
    fontFamily: Inter
    fontSize: 18px
    fontWeight: '400'
    lineHeight: 28px
  body-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  label-bold:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '700'
    lineHeight: 20px
    letterSpacing: 0.05em
  stat-value:
    fontFamily: Montserrat
    fontSize: 24px
    fontWeight: '700'
    lineHeight: 30px
    letterSpacing: -0.01em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  base: 8px
  container-margin: 20px
  gutter: 12px
  stack-sm: 4px
  stack-md: 16px
  stack-lg: 32px
---

## Brand & Style

The design system is engineered for a high-performance intersection of fitness tracking and financial rewards. It targets active individuals who value both physical health and fiscal optimization. The aesthetic is **Modern Corporate**, blending the high-energy urgency of athletic brands with the secure, premium feel of a neo-bank.

The UI evokes an emotional response of "controlled momentum"—it feels fast and energetic yet remains deeply reliable and professional. We utilize a high-contrast dark mode foundation to ensure primary action colors pop, reducing eye strain during outdoor activity while maintaining a sophisticated edge.

## Colors

This design system utilizes a high-contrast, dark-first palette to signify both technical precision and premium status.

- **Primary (Volt Green):** Used for "Action" and "Movement." It represents the fitness aspect—steps, active tracking, and success states.
- **Secondary (Deep Charcoal):** The canvas. This deep, non-pure black provides a sophisticated backdrop that makes biometric data legible.
- **Tertiary (Amber Gold):** Reserved exclusively for "Value" and "Earnings." It distinguishes financial growth from physical activity.
- **Surface/Neutral:** Layers of grey-blue are used to create structural hierarchy and separate card-based content from the background.

## Typography

Typography is the core of the data-heavy interface. We use **Montserrat** for all headlines and numerical data to provide an athletic, bold character. Its geometric nature ensures that large step counts and currency values are impactful.

**Inter** is utilized for body text, descriptions, and labels. Its high x-height and systematic clarity ensure that even small utility text remains legible while the user is in motion. 

- Use `display-lg` for primary daily step counts.
- Use `label-bold` with increased tracking for category headers to create a "technical" feel.
- Numeric data should always use the `stat-value` style to maintain consistent visual weight across different metrics.

## Layout & Spacing

The design system employs a **Fluid Grid** model optimized for thumb-reachability on mobile devices. 

- **The 8px Rhythm:** All padding, margins, and component heights must be multiples of 8px to ensure a tight, engineered look.
- **Safe Margins:** A consistent 20px margin is maintained on the horizontal axis of the viewport to prevent content from crowding the screen edges.
- **Content Stacking:** Use `stack-md` (16px) for the vertical distance between related cards and `stack-lg` (32px) to separate distinct functional sections (e.g., Progress Chart vs. Recent Transactions).

## Elevation & Depth

Hierarchy is established through **Tonal Layers** rather than heavy shadows. In this dark mode environment, depth is signaled by surface luminance: the closer an object is to the user, the lighter its background color becomes.

- **Level 0 (Background):** Secondary Color (#0A0E14).
- **Level 1 (Cards/Containers):** Neutral Color (#1E232D).
- **Level 2 (Modals/Popovers):** A slightly lighter tint of the neutral color with a subtle 1px border at 10% opacity for definition.

Shadows, when used, are "Ambient Glows"—very low opacity (15%) blurs that inherit the primary or tertiary color to suggest the element is emitting light (e.g., the primary "Start Walk" button).

## Shapes

The shape language is **Rounded**, favoring ergonomic comfort over sharp industrialism. 

- **Main UI Cards:** Use `rounded-lg` (16px) to create a soft, modern container for fitness data.
- **Action Buttons:** Use `rounded-xl` (24px) or full pill-shape for primary triggers to make them feel "tappable" and friendly.
- **Selection Indicators:** Small chips and status tags use a 4px (Soft) radius to maintain a distinction from larger structural elements.

## Components

### Buttons
- **Primary:** High-visibility Volt Green (#D4FF00) background with black text. Use for "Start Tracking" or "Claim Reward."
- **Secondary:** Transparent with a 2px Volt Green border.
- **Financial:** Amber Gold (#FFC700) is reserved for "Cash Out" or "Buy" actions.

### Cards
Activity cards should use a high-contrast background (#1E232D) with a subtle inner glow. Metrics (e.g., KM, KCAL) should be right-aligned with the Montserrat `stat-value` style.

### Progress Bars
Sleek, 8px tall tracks. The background track should be `neutral` at 20% opacity. The active fill should be a gradient from the Primary color to a slightly more blue-green tint to suggest movement.

### Input Fields
Dark-filled containers with no borders in their default state. Upon focus, they gain a 2px primary color border and a subtle outer glow.

### Interactive Map
The map should use a custom "Silver" or "Dark" theme with simplified geometry. The "User Path" line must be the Primary Volt Green with a 50% opacity pulse effect to indicate active GPS tracking.