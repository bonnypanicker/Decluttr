# Decluttr design system — "Quiet Instrument"

Decluttr's job is to make deleting apps feel considered, not destructive. The interface
therefore behaves like a measuring instrument: calm surfaces, precise spacing, one loud
number, and nothing decorative competing with it.

## Principles

1. **One hero, everything else quiet.** Only the storage meter carries a saturated fill.
   Every other surface is separated by tone and a 1dp hairline — no drop shadows.
2. **Structure from tone, not chrome.** Cards are fills with a hairline; there is no
   "card soup". If two surfaces are not interactive, they are one surface.
3. **Type does the hierarchy.** Weight is reserved for the row title; large sizes are
   reserved for the hero metric. No all-caps labels.
4. **Sentence case everywhere.** "Archive & uninstall", "Select all", "Restore purchase".
5. **Numbers align.** The metric uses a condensed face so digits read like a readout.

## Tokens

All values live in `app/src/main/res/values/` and are the only approved sources.

### Spacing — `dimens.xml`

| Token | Value | Use |
|---|---|---|
| `ds_space_2 … ds_space_40` | 2dp step | internal padding, gaps |
| `ds_gutter` | 20dp | screen edge for lists, headers, search |
| `ds_radius_sm / md / xl / lg` | 12 / 16 / 20 / 24dp | icon tiles, rows, feature cards, hero & sheets |
| `ds_control_height` | 52dp | buttons and inputs |
| `ds_touch` | 48dp | icon button hit area |
| `ds_icon_tile / _lg` | 44 / 56dp | row leading tile, dialog leading icon |
| `ds_row_min_height` | 68dp | list rows |
| `ds_list_gap` | 8dp | gap between rows |

Lists own their gutters: each RecyclerView has `paddingStart/End = ds_gutter` and rows
have `discovery_item_horizontal_margin` = 0dp, so rows run edge to edge inside the gutter.

### Colour — `values/colors.xml`, `values-night/colors.xml`

| Role | Light | Dark |
|---|---|---|
| Background / surface | `#F2F1EB` cream | `#101310` |
| Row & card fill | `card_fill` `#FBFAF8` | `#1C211C` |
| Hairline | `hairline` `#DCDED5` | `#2A2F29` |
| Brand / primary | `#175E45` | `#9BD3B0` |
| Sage container | `sage_fill` `#DDE9DF` | `#234232` |
| Hero surface | `hero_bg` `#175E45` | `#1E4634` |
| Hero text / sub | `hero_on` / `hero_sub` | `#EDF7F0` / `#B7D5C3` |
| Hero gauge saved / track | `hero_saved` / `hero_track` | `#9BD3B0` / `#7FB79B` |
| Metadata pill | `tag_bg` / `tag_text` | `#24352B` / `#A9D2BB` |

Semantic roles only: never reference `Cream*`/`Dark*` from a layout — use theme
attributes (`?attr/colorSurface`, `?attr/colorOnSurfaceVariant`, …). The complete M3
surface ladder (`Container*`, `Dim`, `Bright`, `Low`, `Lowest`, `Inverse`) is defined so
Material defaults never leak a purple tint.

Contrast: body text ≥ 4.5:1 on its surface; hero sub-text ≥ 6:1; metadata pills ≥ 5:1 in
both modes.

### Type — `type.xml`

| Appearance | Size / face | Use |
|---|---|---|
| `Toolbar` | 20sp medium, −0.015 tracking | screen titles, dialog app name |
| `Headline` | 24sp medium, −0.012 | dialog titles, empty-state titles |
| `Metric` | 44sp condensed medium | storage hero number only |
| `SectionHeader` | 13sp medium | group labels ("Account", "Appearance") |
| `RowTitle` | 15sp medium | row name, link rows |
| `RowMeta` | 13sp regular | secondary detail |
| `Body` | 14sp regular | paragraphs, benefits |
| `Label` | 12sp medium, 0.04 tracking | pills, counters, chips |
| `Price` | 28sp medium | paywall price |
| `EmptyTitle` | 17sp medium | empty-state headline |

M3 roles are remapped (`textAppearanceTitleMedium` → `RowTitle`, etc.) so untouched
widgets inherit the scale automatically.

## Components

- **Buttons** — 52dp, 16dp corners, bold sentence-case label, zero insets.
  `Widget.Decluttr.Button` (filled), `.ButtonOutlined`, `.ButtonTonal`.
- **Cards** — elevation 0 always. `Widget.Decluttr.Card` (tonal fill),
  `.Card.Feature` (fill + hairline, 20dp), `.Card.Accent` (the same frame with a
  2dp `colorPrimary` stroke, used only by the two Discover entry cards),
  `.Card.Hero` (hero fill, 24dp).
  The hero card reads top to bottom as one instrument: icon tile + title/subtitle,
  the 44sp reading with an "of x in apps" qualifier, then one gauge with two
  segments — accent for space already returned by archiving, `hero_on` for space
  still reclaimable — the archived share chip, a key line ("12 apps archived ·
  2.1 GB saved"), a hairline and one trust footnote. It navigates to Rarely Used
  Apps, and drops the reclaim segment with a check icon when there is nothing left
  to archive. It is composed only once Usage Access is granted — until then the
  permission card is the top of Discover, so the user never sees a hero reading a
  dash — and it also appears without the permission when archived apps have space
  saved to report.
- **App bar** — 56dp, surface fill, no elevation. The left cluster is the brand mark
  (`@drawable/ic_brand_mark`, a 985 × 1014 crop of the supplied artwork
  `docs/brand/header-source.png`, exported at 249 × 256) drawn 28dp tall and tinted
  `?attr/colorPrimary`, because the mark's flat `#034B35` disappears on the dark
  surface, followed by the app name in `TextAppearance.Decluttr.Toolbar`. The mark is
  decoration (`importantForAccessibility="no"`); the name is what TalkBack reads.
  The Get Pro pill sits at the end on both tabs. It reflects the account, never the
  Play connection: a billing refresh must not hide the pill that started it, or every
  tap blinks.
- **Launcher icon / splash** — both are generated from
  `app/src/main/assets/icon_final.png` by `tools/generate-app-icons.ps1`; rerun it
  instead of editing the PNGs. The adaptive icon is the white mark alone on the
  `ic_launcher_background` token, which is the artwork's own `#07593C`, so the
  launcher mask shapes the icon. The mark is half the 108dp layer's height, which
  keeps it inside the 66dp safe zone on every mask; the generator refuses to write
  an icon that would be clipped. The splash has no icon background, so Android 12+
  fits its image into 288dp and masks everything outside a centred 192dp circle
  (2/3 of the image); `ic_splash_foreground` therefore carries the green disc at
  64% of its 432px layer, inside that circle at all four cardinal points. A disc
  larger than the mask is clipped flat where it crosses the circle's top, bottom,
  left and right.
- **Chips** — 38dp height, 10dp corners, checked = brand fill.
- **Search field** — `colorSurfaceContainerHighest`, 16dp corners, 52dp tall, no stroke.
  On Archive the hint runs as a ticker while the field is empty: "Search", then the
  space archiving has returned ("~1.7GB saved"), then back, on a 3s beat. The ticker
  stops as soon as the field has focus or text, and stays on "Search" when nothing is
  archived. That figure replaces the old freed-space pill in the toolbar.
- **Selection bar** — floating feature card, 12dp inset, 52dp actions; the list gets
  120dp bottom padding while it is visible.
- **Full-screen list pages** — Wishlist, Reinstalled apps, Rarely Used Apps and Large
  Apps are nav destinations, not dashboard states. Each has its own back-button
  header + title, with no app bar, settings button or bottom navigation. Root and
  list apply system-bar insets; Rarely Used / Large Apps keep the sort chips,
  Select all, selection bar and system uninstall/review flow.
- **Wishlist FAB** — an extended floating button ("Wishlist" + bookmark icon) pinned
  bottom-end on Archive, `Widget.Decluttr.Fab`: evergreen fill, 16dp corners, 0
  elevation like everything else (no shadow). It replaces the overflow-menu entry, so
  the ⋮ menu now holds Reinstalled Apps alone. The archive list carries
  `@dimen/ds_fab_clearance` bottom padding so the last row scrolls clear of it.
- **Bottom sheets / dialogs** — 24dp corners, tonal surface, hairline, 0 elevation;
  scrim `@color/scrim`.
- **Destructive actions** — a confirmation dialog that names what disappears and that it
  cannot be undone, then one row that disables itself and reads "Deleting…" until the
  erasure finishes. Account deletion reauthenticates with Google first, because Firebase
  refuses to delete an account without a recent login, and erases cloud data before the
  account so a failure never leaves an account whose data is already gone.
- **Onboarding** — native six-step pager (`screen_auth`), fixed brand/skip bar,
  six-segment step indicator, and bottom actions. Each slide owns an accent palette
  (`values/onboarding_colors.xml` with a night override) that tints the tag, backdrop
  glow, illustration card, and primary call to action; every accent role ships with a
  paired foreground so contrast stays above 4.5:1. Uses the Quiet Instrument tokens in
  both modes: headline `Headline`, body `Body`, illustrations as hairline cards with
  decorative icons/tiles hidden from TalkBack. The final slide carries Google sign-in,
  guest entry ("Maybe later"), Terms/Privacy links, and the cloud-archive disclaimer
  as readable body copy. Motion follows the system animation scale: staggered copy and
  row entrances, an accent backdrop cross-fade, step-indicator transitions, and slow
  ambient drift on the phone and cloud motifs. All of it is skipped when animations are
  turned off. The clutter slide frames a realistic phone shell with side keys, a filled
  status bar (time, punch-hole camera, signal/wifi/battery), a dock and gesture bar,
  and crafted vector app icons rather than text placeholders; the same semantic icon
  set replaces monograms and letter tiles across the shelf, archive, notes, discovery
  and cloud slides. No `WebView` or remote fonts.
- **Motion** — tab switch fades (`TRANSIT_FRAGMENT_FADE`, reordering allowed); nav
  actions use `nav_fade_in/out`; tappable cards share `@animator/press_scale`.

## Adding a screen

1. Build with tokens only — no literal colours, sizes or radii.
2. One interactive surface per visual group; separate with a hairline, never a shadow.
3. Text: `RowTitle` for the name, `RowMeta` for detail, `Label` for pills. Sentence case.
4. Verify in both light and dark (`ThemePreferences` defaults to dark).
5. Keep ids stable — adapters and fragments bind by id.
