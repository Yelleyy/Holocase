# HoloCase

CS2-style 3D case opening for **Paper 26.3**. The roulette is built from display entities floating in front of
the player, so nobody needs a mod or a resource pack. Only the player opening the case can see the screen.

## Features
- Scrolling card roulette with ease-out animation, tick sounds and near-miss landings; the result is rolled
  before the spin and stored in `pending.yml`, so a disconnect or crash never loses a prize.
- On-screen buttons: **OPEN**, **RATES** (drop chance per reward and rarity) and **CLOSE**.
- Three ways to open a case: the command, right-clicking a bound block, or a **box item** (right-click or place it
  and the case opens and spins at once).
- Case-bound keys (plain items can't open a case), rewards defined as console commands (`%player%`).
- Every message editable in `messages.yml` (MiniMessage).

## Requirements
- Paper **26.3** and Java **25+**. No other plugins required.

## Install
Download `HoloCase.jar` from the [Releases](../../releases) page into your server's `plugins/` folder and restart.

## Commands & permissions
| Command | Permission |
|---|---|
| `/holocase open <case>` | `holocase.open` (default: everyone) |
| `/holocase givekey <player> <case> [n]` | `holocase.admin` |
| `/holocase givebox <player> <case> [n]` | `holocase.admin` |
| `/holocase bind <case>`, `unbind`, `blocks` | `holocase.admin` |
| `/holocase list` | everyone |
| `/holocase reload` | `holocase.admin` |

Alias: `/hcase`.

## Configuration
`plugins/HoloCase/cases.yml` - cases, rarities, rewards (weight, display item, commands). Example:

```yaml
cases:
  scroll_case:
    title: "<gradient:#FFE27A:#FF9A1F><bold>CASE"
    subtitle: "<white>SCROLL CASE"
    key-item: "TRIPWIRE_HOOK"
    box-item: "ENDER_CHEST"
    spin-duration-ticks: 120
    rarities:
      R:  { color: "#55FFFF", label: "<aqua>R" }
      SSR: { color: "#FFAA00", label: "<gold>SSR" }
    rewards:
      diamond:
        rarity: "R"
        weight: 30.0
        display-name: "<white>Diamond x3"
        footer-text: "<aqua>Diamond x3"
        material: "DIAMOND"
        commands: ["give %player% diamond 3"]
```

`messages.yml` holds every text; `locations.yml` and `pending.yml` are written by the plugin.

## Build
```
gradle build                              # jar in build/libs
gradle build -PdeployDir=/srv/mc/plugins  # jar straight into a server
```
Needs JDK 25.

## Limitations
- Tested on Paper 26.3 only. Not for Folia, Spigot or older versions.
- Bedrock (Geyser) players probably can't see the display entities (untested).
- The player is held in place by cancelling movement; the camera itself can't be locked.

## License
MIT
