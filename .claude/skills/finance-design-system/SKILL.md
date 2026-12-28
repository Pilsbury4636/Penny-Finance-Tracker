---
name: finance-design-system
description: Design rules for the Finance website in web/. Use when adding, restyling or reviewing any screen, form, list, button, chart or colour there. Holds the real tokens, layout and component rules, and a pre-ship checklist.
---

# Finance design system

For the React website in `web/`. All styles live in `web/src/styles.css`. Its tokens win over general advice.

## Audience and main action

- **Who:** one person keeping track of their own money, often on a phone.
- **Main question:** "How much do I have, and where did it go?"
- **Main action:** open an account and add a transaction.
- **Idea:** banks wrap bundles of cash in colored paper straps. Here each account type has its own strap color.
  **Color only means money.** Buttons, links and menus are ink, never a strap color.

## Tokens

Colors are `light-dark(light, dark)` custom properties. Never write a raw color in a rule.

| Token | Light | Dark | Use |
|---|---|---|---|
| `--page` | `#ffffff` | `#171c2e` | Background, input fill, text on buttons |
| `--text` | `#1b2447` | `#e9ecf6` | Text, amounts, links, buttons, spending bars |
| `--muted` | `#5b6382` | `#a3abc6` | Types, dates, hints, small row actions |
| `--line` | `#dfe3ee` | `#303854` | Dividers only |
| `--field-line` | `#7f87a5` | `#6f789b` | Input and select borders |
| `--danger` | `#a8202f` | `#ff9f9f` | Errors, and deleting an account |

| Account type | `--strap` light | `--strap` dark | `--on-strap` light / dark |
|---|---|---|---|
| Checking | `#2b62b5` | `#5b8fe0` | white / `#101426` |
| Savings | `#7a4fb0` | `#9a75d6` | white / `#101426` |
| Cash | `#149a8c` | `#2fa89a` | `#101426` in both |
| Investment | `#b8860b` | `#b98a1e` | `#101426` in both |
| Credit card, and owed | `#a8202f` | `#dc5f5c` | white / `#101426` |

Set `data-type` on an element to get its `--strap` and `--on-strap`. Calculated contrast: text at least 4.5:1,
input borders and straps at least 3:1. The five straps passed a color blindness check in both modes, in the order
blue, gold, purple, teal, red. Check again before changing one or adding a type.

- **Type:** Archivo only, served from our own site. `.headline` is the wide cut (118%, 700, 36 to 56px): one per
  screen. Otherwise 14px small, 15px labels, 16px body at 1.5, 18px `h2`, 28px `h1`. Weights 400, 600, 700.
- **Space:** 4, 8, 12, 16, 20, 24, 32, 48px. Less space inside a group than between groups.
- **Corners:** 6px on inputs and buttons. Straps, strips and bars are square, like cut paper.
- **Width:** 960px content, 640px for a single narrow column, 384px for login and sign-up.
- **Motion:** only to show what changed, such as the strip after a new balance. 300ms, none under
  `prefers-reduced-motion`.

## Layout rules

1. Put the answer first: the headline amount comes before everything else.
2. No cards. Space and thin dividers separate things.
3. The top bar, headline and list share one left edge.
4. One column under 768px. Above it, the list is on the left and the add button, or its form, on the right.
5. Keep all menu items visible on a phone while there are four or fewer. Don't hide them behind an icon.
6. Each screen has its own address and page title. Add the address in `Screen` in `App.tsx`, and move between
   screens with `Link` or `navigate`.

## Component rules

- **Split strip** (`AccountSplit`): one block per account with money in it, biggest first, to scale. What is owed
  has its own bar on the same scale. It is the one bold thing on the site, so don't add a second.
- **Strap header:** an opened account starts with a full-width band in its color, with its name and balance.
- **Adding:** use `AddPanel`. The form replaces the button, and the focus returns to the button afterwards.
- **Rows:** name and detail on the left, amount and small muted actions on the right. An account row shows only
  **Edit**; its name, balance and delete are in that form.
- **Transactions:** grouped under their day. The row doesn't repeat the date.
- **Buttons:** one filled button per form, at least 44px tall. Small actions are at least 24px tall.
- **Amounts:** always `formatMoney` and `.amount`. Minus for money out, plus for income. Never color alone.
- **Forms:** use `Field`. The label is always visible, and the error sits under its own box in plain words.
- **States:** every list needs loading, empty (say what to do next) and error. Buttons say what is happening ("Saving…").
- **Charts:** horizontal ink bars, with the name, amount and percent written out. No pie charts.
- **Headings:** every screen starts with `PageHeading`, which moves the focus and names the tab. Use `unseen`
  when the headline amount says it all.

## Avoid on this site

- Marketing-page tricks in the app: giant headings, illustrations, scroll animations, pop-ups.
- A second typeface, icon packs or UI libraries for something a few lines of CSS can do.
- Gradients, glass effects, shadows and cards. Strap colors as decoration.
- Rounding an amount in a way that hides cents, or invented numbers in examples presented as real.

## Before shipping

- [ ] The most important number is visible without scrolling at 390px
- [ ] Looked at 390, 768 and 1440px, in light and dark
- [ ] No sideways scrolling, including with a 100-letter name and a 15-digit amount
- [ ] Works by keyboard alone, with focus always visible
- [ ] New colours measured: 4.5:1 for text, 3:1 for input borders and icons
- [ ] Loading, empty and error states seen, not assumed
- [ ] `npm.cmd test`, `npm.cmd run lint` and `npm.cmd run build` pass

## What the references showed

Studied 2026-12-28 at 1440 and 390px. These are public home pages, not signed-in screens, so rules about lists
and rows come from the audit of this site and accessibility standards, not from these sites.

| Rule | Evidence | Why it helps |
|---|---|---|
| Most text in one font family | 10 of 10 | Quicker to scan |
| Dark tinted text, not pure black | 9 of 9 light sites | Softer over long reading |
| Most common text size is 16 to 18px | 8 of 10 (Increase 14, Linear 15) | Readable without zooming |
| No sideways scrolling on a phone | 10 of 10 | Nothing is hidden |
| Most common transition is 0.3s or less | 7 of 10 | Feels immediate |
| The product itself is on the first screen | 6 of 10 | People see what it does |

Ideas worth keeping, never their look: Monarch and Copilot sell "all your accounts in one place", so the combined
total matters. Lunch Money says what it is in one plain sentence. Linear keeps everything but the main action quiet.

Sites: copilot.money, monarch.com, ynab.com, lunchmoney.app, up.com.au, aave.com, family.co, increase.com,
hlbgrosscollins.com, linear.app.
