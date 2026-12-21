<h1 align="center">FNaFWorldDS</h1>

<p align="center"><strong>A dual-screen Android launcher for FNaF World Refreshed on the AYN Thor.</strong></p>

<p align="center">
  <a href="https://github.com/Maddex712/FNaFWorldDS/stargazers"><img src="https://img.shields.io/github/stars/Maddex712/FNaFWorldDS?label=Stars&amp;logo=github" alt="Stars"></a>
  <a href="https://github.com/Maddex712/FNaFWorldDS/releases"><img src="https://img.shields.io/github/downloads/Maddex712/FNaFWorldDS/total?label=Downloads&amp;color=brightgreen" alt="Downloads"></a>
  <a href="https://github.com/Maddex712/FNaFWorldDS/releases/latest"><img src="https://img.shields.io/github/v/release/Maddex712/FNaFWorldDS?label=Release" alt="Latest release"></a>
</p>

<p align="center">
  <a href="https://github.com/Maddex712/FNaFWorldDS/releases/latest/download/FNaFWorldDS.apk"><img alt="Download FNaFWorldDS.apk" src="https://img.shields.io/badge/Download-FNaFWorldDS.apk-2463ce?style=for-the-badge&amp;logo=android&amp;logoColor=white"></a>
  <a href="https://gamejolt.com/games/FWrefreshed/946129"><img alt="Get Refreshed 1.6.1 for Android on Game Jolt" src="https://img.shields.io/badge/Required-Refreshed_1.6.1-563d99?style=for-the-badge"></a>
  <a href="https://buymeacoffee.com/maddex712"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Maddex712-FFDD00?style=for-the-badge&amp;logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee"></a>
</p>

<p align="center">
  <a href="shots/title.png"><img src="shots/title.png" width="440" alt="Title artwork above Start, Credits, Settings and Quit on the lower display"></a>
</p>

<p align="center">Keep the world and battles on the widescreen display. Use the bottom touchscreen to check the map, rearrange both teams and choose attacks.</p>

<p align="center"><a href="#installation">Installation</a> · <a href="#controls">Controls</a> · <a href="https://github.com/Maddex712/FNaFWorldDS/releases">Releases</a> · <a href="BUILDING.md">Build from source</a></p>

## [0.7 · Drag a character straight into your party](https://github.com/Maddex712/FNaFWorldDS/releases/tag/v0.7)

Drag an unlocked portrait onto a blue or pink slot. The gold outline shows where it will land. Lift to replace just that teammate. If the character is already on either team, the two trade places.

<p align="center">
  <a href="shots/drag.png"><img src="shots/drag.png" width="410" alt="Golden Freddy lifted from the roster, with Chica’s third blue slot outlined in gold"></a>
  <a href="shots/party.png"><img src="shots/party.png" width="410" alt="Golden Freddy in blue slot three, with his stats and moves on the top display"></a>
</p>

<p align="center"><em>Golden Freddy takes Chica’s place. The other seven slots stay put, and Chica is still available in the roster.</em></p>

Drop outside the slots to cancel. If you're building a team from scratch, fill the next empty slot in order. Tap **Done**, then **Save** on the world map to keep your changes.

## Installation

1. On an Android 11 or newer device, install the **1.6.1 Android Port** from the [Refreshed team’s Game Jolt page](https://gamejolt.com/games/FWrefreshed/946129). Keep it installed.
2. Download and install [**FNaFWorldDS.apk**](https://github.com/Maddex712/FNaFWorldDS/releases/latest/download/FNaFWorldDS.apk) on the same device.
3. Open **Refreshed • Dual** on the top screen. Tap **Start!** below and choose a save slot.

FNaFWorldDS loads the game from the installed Refreshed app. The launcher download contains no game files. **Your four save slots are separate** from the ones in the original app. Update the launcher in place to keep them.

<details>
<summary>Already installed Refreshed but still seeing the install prompt?</summary>

The launcher checks for the exact Android build it supports. A different release or a repackaged APK will fail the check. The supported file is `fw1.6.1-mobile.apk`, package `com.refreshed.androidport`. Its SHA-256 is `aaca292238582971ab102464c7f872984d5a73a8e383c47ab0fed09332b61711`.

</details>

## Playing on two screens

<p align="center">
  <a href="shots/field.png"><img src="shots/field.png" width="410" alt="Fazbear Hills above a live map with the player marker, warp destinations and field shortcuts"></a>
  <a href="shots/battle.png"><img src="shots/battle.png" width="410" alt="A battle against two Mechrabs above Freddy’s four attacks, Run, guard and team switch"></a>
</p>

**Exploring.** Follow your position on the lower map. Tap to zoom, drag to move, or jump to an unlocked warp point. Party, Chips, Bytes, Fight and Save are always within reach on the map screen.

**Battles.** The lower panel shows the active character’s moves. Tap an attack, guard, switch teams or run as those actions become available. The upper screen keeps the enemies, party and health bars in view.

<p align="center">
  <a href="shots/pause.png"><img src="shots/pause.png" width="410" alt="Fazbear Hills paused above the lower screen’s Resume, Options, Controls and Quit Game menu"></a>
</p>

**Menus.** Choose a file, manage your party or pause from the lower screen. Open **Options → Use Top Only** to play on a single screen. Choose **Use Both Screens** to switch back.

## Controls

| Where | Default controls |
| --- | --- |
| Field | Stick or D-pad to move · **X** zoom · **Y** Party · **L** Chips · **R** Bytes |
| Party | D-pad and **A** select · **L / R** change page · **Y** inspect moves · **X** Done |
| Replace from the roster | Highlight a portrait, hold **A**, press **Down**, then move left or right. Release **A** to drop or press **B** to cancel. |
| Swap teammates | Highlight a numbered slot, hold **A**, move left or right and release. |
| Battle | D-pad and **A** to choose an attack |
| Pause | **Start** or **Back** to open · **B** to go back · **Controls** to remap |

**Need to touch something on the top screen?** Press **R3** or tap the bottom screen with two fingers. Tap or drag below to point at the same spot above, or use the stick and **A**. Press **B** to return to the split layout.

## Tested on AYN Thor

The upper display runs at 1920 × 1080 and the lower panel at 1240 × 1080. Both presented at 59.89 fps during a party drag. Testing covered saving and reloading a replacement, entering combat with the new team, and switching screen modes. The full campaign, every minigame and other handhelds remain unverified.

[Report an issue](https://github.com/Maddex712/FNaFWorldDS/issues/new) with your device, Android version, launcher version and the steps that led to the problem. For layout issues, include both screens if possible.

## Past update additions

- **0.6** let teammates trade places within or across teams.
- **0.5** split the party roster and character details across the two displays and widened menus.
- **0.4** added the Refreshed pause menu, map zoom options and controller profiles.
- **0.3** brought the live map, battle commands and separate saves to the Refreshed build.

[Full release notes](CHANGELOG.md)

## Credits

FNaFWorldDS is an independent project by [Maddex712](https://github.com/Maddex712). [Pyturret and the Refreshed team](https://gamejolt.com/games/FWrefreshed/946129) created the Android game this launcher uses. Original FNaF World by Scott Cawthon. Display detection and controller profiles come from [WiiDS](https://github.com/Maddex712/WiiDS).
