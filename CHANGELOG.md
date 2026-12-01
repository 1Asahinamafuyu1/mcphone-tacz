# Changelog

## 1.0.0

- New mod icon: a rangefinder-style reticle, drawn at 512 / 400 / 256 / 128. The jar now
  ships the 400px version as `logo.png`.
- First version numbered as stable; behaviour is unchanged from 0.5.4 apart from the icon
  and the version string.

## 0.5.4

- Added `logoFile` and a 400x400 logo to the jar, for the mod list and mod hosts.
- Packaging for CurseForge: the jar, README, changelog, licence and a 512x512 project icon.

## 0.5.3

- Every two-column row now gives the value its space first and lets the label shrink.
  Previously labels were measured first, so any value wider than about 19px was clipped
  to `+3...` — that hit the attribute sheet, the menu counters, the stat sheet and the
  ammo/armory/stat lists.
- List rows keep the gun name first: the right-hand value is capped at a third of the width.

## 0.5.2

- Fixed the attribute sheet clipping values to `+3...`: the value column was a hard 22px.

## 0.5.1

- Renamed the App to **Gun Terminal**; the old name only described the index page.
- Rewrote the store description to cover all five pages.

## 0.5.0

- Added a 3px scrollbar with a draggable thumb to every list.
- Attribute rows raised from 12 to 64, since the page can now scroll.

## 0.4.0

- Attachment page now lists every gun in the inventory **and** inside Sophisticated
  Backpacks, instead of the main-hand gun only.
- Added a live stat sheet per gun: base value, value after attachments
  (`AttachmentCacheProperty`), and the item's attribute modifiers — where Apotheosis
  affixes and gun enchantments end up.

## 0.3.0

- Made it a store App: sold for one Gun Smith Table.
- Added ammo list, attachment workbench, armory scan and stats.
- Armory, stats and attachment writes are server-side; the client only asks.

## 0.2.0

- Merged the client and common gun indexes, so packs that ship guns without models
  still appear.
- Added a pack page (name, version, gun count) and a pack filter.

## 0.1.0

- First release: gun index with search, per-gun stat sheet, inside the phone screen.
