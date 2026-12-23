# Auction House Sniper (Fabric, Minecraft 1.21.11, client-side)

**Status:** v1.0.0 source. It has passed a Java syntax check, and the price parser was run on sample lines.
It has NOT been compiled against Minecraft or tested in game.

**Rules:** many servers ban auto-buying, auto-refresh and macros, and may ban you for using them.
Ask first. Both features are off by default. The mod does not hide itself or evade anti-cheat.

## Build the JAR
Option A, no local setup: create a GitHub repository, upload the CONTENTS of this folder (including the hidden
`.github` folder), open **Actions > build**, and download the `ahsniper-jar` artifact. Unzip it.

Option B, local: install JDK 21 and Gradle 9.9.4, then run `gradle build` here (first run downloads Minecraft).
The Gradle wrapper is not included; `gradle wrapper` creates one.

Use `build/libs/ahsniper-1.21.11-1.0.0.jar` (not a `-sources` jar).

## Install
Put the JAR and Fabric API in `.minecraft/mods/`, with Fabric Loader installed. Mod Menu is optional.

## Use
| Key | Action |
|---|---|
| O | Open menu (also via Mod Menu) |
| K | Sniper on/off (starts off every session) |
| J | Over an item in a container: make a target from it and copy all its data to the clipboard |

1. Open the AH, hover the item, press J.
2. In **Target Items > Edit**, set a max price (`2500`, `2.5k`, `3m`), check the fields, set Enabled.
   Remove fields that vary between copies of the item.
3. Press K and open the AH.

## Matching
All filled fields must match. Lore and enchantments take several entries separated by `;`.
- `sharpness:5` matches a vanilla enchantment; `Lifesteal III` matches custom enchants written in lore.
- Custom data matches the NBT text, ignoring quotes and spaces, e.g. `mmoitems:id:RUBY`.
- STRICT: case-sensitive. NORMAL: ignores case, spacing and small caps. FUZZY: also allows a similar
  exact name (sensitivity setting); FUZZY targets never auto-buy.

Items whose identifying data the server does not send to the client cannot be told apart.

## Matching your server (Settings, or `config/ahsniper.json`)
- A screen is scanned only if its title matches the AH title regex.
- A listing needs one readable lore price after a price label. Doubtful or conflicting prices are ignored.
- Purchases count only when a chat message matches the success regex.
- `confirmButtonRegex`, `failureRegex`, `refreshButtonRegex`, `refreshTicks`, `clickDelayTicks` are file-only.
  Edit the file with the game closed.

## Auto-buy
Needs both the global toggle and the target's toggle. It re-checks the listing before clicking. On a confirm
screen it requires the same item and no different price, otherwise it stops and leaves the screen to you.
One purchase runs at a time, limited per session. Test with a cheap item and a limit of 1 first.

## Limits
- Only the page you have open is scanned; it does not turn pages.
- Identical listings are remembered so they are not processed twice (until Reset session or restart).
- "Only new listings" treats the first page seen after enabling as old.
- Sodium: the mod changes no world rendering, so no conflict is expected (untested).
