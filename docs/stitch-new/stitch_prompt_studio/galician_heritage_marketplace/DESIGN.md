---
name: Galician Heritage Marketplace
colors:
  surface: '#fffdf8'
  surface-dim: '#e0d8d5'
  surface-bright: '#fff8f5'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#faf2ee'
  surface-container: '#f4ece8'
  surface-container-high: '#eee7e3'
  surface-container-highest: '#e9e1dd'
  on-surface: '#1e1b19'
  on-surface-variant: '#424843'
  inverse-surface: '#33302d'
  inverse-on-surface: '#f7efeb'
  outline: '#727973'
  outline-variant: '#c2c8c1'
  surface-tint: '#486552'
  primary: '#284434'
  on-primary: '#ffffff'
  primary-container: '#3f5c4a'
  on-primary-container: '#b2d3bc'
  inverse-primary: '#aeceb8'
  secondary: '#625e59'
  on-secondary: '#ffffff'
  secondary-container: '#e5ded8'
  on-secondary-container: '#66625d'
  tertiary: '#583437'
  on-tertiary: '#ffffff'
  tertiary-container: '#724b4e'
  on-tertiary-container: '#f2bec1'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#c9ead3'
  primary-fixed-dim: '#aeceb8'
  on-primary-fixed: '#032012'
  on-primary-fixed-variant: '#304d3c'
  secondary-fixed: '#e8e1db'
  secondary-fixed-dim: '#ccc5bf'
  on-secondary-fixed: '#1e1b17'
  on-secondary-fixed-variant: '#4a4641'
  tertiary-fixed: '#ffdadb'
  tertiary-fixed-dim: '#edbabd'
  on-tertiary-fixed: '#301316'
  on-tertiary-fixed-variant: '#623d40'
  background: '#fff8f5'
  on-background: '#1e1b19'
  surface-variant: '#e9e1dd'
  bg: '#f3eee4'
  line: '#e7e0d4'
  ok-bg: '#ecfdf3'
  ok-text: '#166534'
  wait-bg: '#fff7ed'
  wait-text: '#9a3412'
  danger-bg: '#fef2f2'
  danger-text: '#b91c1c'
typography:
  headline-lg:
    fontFamily: Source Serif 4
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Source Serif 4
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
  headline-sm:
    fontFamily: Source Serif 4
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 28px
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
  body-sm:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.02em
  headline-lg-mobile:
    fontFamily: Source Serif 4
    fontSize: 24px
    fontWeight: '700'
    lineHeight: 32px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  container-max: 1152px
  form-max: 768px
  map-max: 1280px
  gutter: 1rem
  margin-mobile: 1.25rem
  margin-desktop: 2rem
---

## Brand & Style

The design system for this marketplace is rooted in the "HORECA Galician" identity—a professional tool for hospitality veterans that feels grounded, reliable, and tactile. It departs from generic SaaS aesthetics by adopting a philosophy of **Editorial Utility**, drawing inspiration from physical ledgers, traditional newspapers, and the natural tones of the Galician landscape.

The brand personality is **Traditional yet Efficient**. It evokes the feeling of a high-quality physical catalog or a specialized trade publication. The visual style is a blend of **Minimalism** and **Tactile Design**, utilizing heavy paper-like surfaces, ink-pressed typography, and organic colors. It prioritizes information density for operational tasks while providing a warm, inviting atmosphere that respects the industry's human-centric nature.

## Colors

The palette is centered around the "Paper, Ink, and Olive" theme, replacing digital blues with organic, high-contrast tones.

- **Primary (--accent):** A deep olive green used exclusively for primary actions and active states.
- **Background & Surface:** The base uses a muted bone-colored paper tone (`#f3eee4`), while interactive containers and cards use a brighter, warm white (`#fffdf8`) to create subtle hierarchy.
- **Typography:** "Ink" is represented by a near-black stone color (`#1c1917`) for maximum legibility, with a muted stone gray (`#57534e`) for secondary metadata.
- **Status Tones:** Functional colors for success, pending, and error states are desaturated to maintain the professional, earth-toned aesthetic while ensuring clear communication.

## Typography

The typography follows an **Editorial vs. Operational** strategy. 

**Source Serif 4** is used for all display and heading roles, providing an authoritative and elegant "printed" feel. To maintain professional density, headings are capped at moderate sizes.

**Inter** handles all functional UI elements, data tables, and body copy. It provides the necessary clarity for high-density lists and complex forms. Use `label-md` for buttons and navigation items to ensure they feel distinct from body narrative.

## Layout & Spacing

This design system utilizes a **Fixed Grid** approach for content clarity, centered within the viewport. 

- **Density:** High density is preferred for list views and data tables to allow industry professionals to scan information quickly.
- **Breakpoints:**
  - **Mobile (<768px):** Single column with 20px margins. Navigation shifts to a bottom bar for Hosteleros.
  - **Tablet (768px - 1024px):** 12-column grid, 768px max-width for forms.
  - **Desktop (>1024px):** 12-column grid with 1152px max-width for standard marketplace browsing.
- **Rhythm:** Use an 8px base unit for all margins and paddings. Generous whitespace is reserved exclusively for "Success" or "Confirmation" moments to provide psychological relief after dense tasks.

## Elevation & Depth

Hierarchy is achieved through **Tonal Layers** rather than dramatic shadows. 

The design is "flat but structured." Subtle separation is created using:
- **Depth:** Elements use a single, extremely soft shadow: `0 1px 2px rgb(28 25 23 / 6%)`. This mimics the slight lift of a piece of paper on a desk.
- **Outlines:** All cards and containers must use a 1px solid border in `--line` (`#e7e0d4`).
- **Contrast:** The shift from the `--bg` paper tone to the `--surface` white tone provides the primary visual cue for interactive zones. Avoid using background blurs or complex gradients.

## Shapes

The shape language is structured and approachable, avoiding both sharp industrial corners and overly bubbly consumer shapes. 

- **Cards & Containers:** Use a radius of `1rem` (16px) to frame content comfortably.
- **Buttons:** Use a slightly tighter radius of `0.75rem` (12px) to ensure they feel like distinct, clickable objects within the softer card containers.
- **Inputs:** Follow the button radius for consistency in form rows.

## Components

### Buttons
- **Primary:** Background `--accent`, text white. `0.75rem` radius. 
- **Secondary:** Border 1px `--line`, background `--surface`, text `--ink`.
- **Constraint:** Maximum one primary CTA per screen to maintain a focused user funnel.

### Cards
- Always use `--surface` background and 1px `--line` border.
- Padding should be 1.5rem (24px) for desktop and 1rem (16px) for mobile.
- Use the subtle 1px shadow for elevation.

### Status Badges
- Small, rounded-full pills using the `--ok`, `--wait`, and `--danger` background/text pairings.
- Must always include text labels (not just icons) for accessibility.

### Input Fields
- Background `--surface`, border 1px `--line`.
- Labels use `label-md` in `--ink`. 
- Placeholder text uses `--ink-muted`.

### Maps
- Map containers should match card radius (`1rem`) and include `overflow: hidden`.
- Height is fixed between 420px and 520px depending on context.

### Lists
- High-density layout with 1px horizontal dividers using `--line`.
- Use Skeleton loaders with a soft pulse animation during all data fetching to prevent layout shifts.