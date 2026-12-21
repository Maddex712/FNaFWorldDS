# Building FNaFWorldDS

Use Python 3.10 or newer, JDK 21 with `javac` on PATH, and the Android SDK with **Platform 34** and **Build Tools 34.0.0**. The build uses only the Python standard library. The commands below run from the repository root.

## Check the layouts

```sh
python build.py --test
```

This requires only Python and the JDK. The test exercises 108 field layouts and 150 party layouts, including touch targets at six display shapes.

## Build an APK

Set `ANDROID_HOME` to the SDK directory, or supply its location with `--sdk`.

```sh
python build.py --sdk "path/to/android-sdk"
```

Find the verified debug build at `build/FNaFWorldDS-debug.apk`. The script creates a local Android debug keystore if one does not exist. Use `python build.py --unsigned` with `ANDROID_HOME` set to produce an aligned APK for independent signing.

**Keep signing keys separate.** Android requires matching signatures for in-place updates. A local debug build cannot update the public APK. Use a separate test device if you have saves you want to keep. Uninstalling the launcher removes its local saves.

## Project layout

- [Host.java](app/Host.java) verifies the installed game package and loads its resources. [Factory.java](app/Factory.java) connects the activity to that runtime.
- [DualActivity.java](app/DualActivity.java) manages the displays, controller input and pause menu. [WorldView.java](app/WorldView.java) adapts the upper camera.
- [GameDeck.java](app/GameDeck.java) draws the lower controls. [PartySwap.java](app/PartySwap.java) checks ownership, team membership and slot changes before committing a drop.
- [interfaces.py](app/interfaces.py) and [render_api.py](app/render_api.py) generate compile-time declarations and a rendering delegate. The declarations stay out of the APK. No game download is needed to compile.
- [WiiDsDisplays.java](app/WiiDsDisplays.java), [WiiDsScreens.java](app/WiiDsScreens.java) and [PadProfiles.java](app/PadProfiles.java) adapt display and input helpers from [WiiDS](https://github.com/Maddex712/WiiDS). No separate checkout is needed.

To play, follow the [installation instructions](README.md#installation). The launcher requires the exact Android build listed there.
