# Working on Riptide HUD

## Build and test

Install a JDK 25 and run the wrapper from the project root. The first build needs internet access to download Gradle, the Minecraft client and the compile dependencies.

**Windows PowerShell**

```powershell
.\gradlew.bat clean build
```

**Linux and macOS**

```sh
bash gradlew clean build
```

The installable JAR is in `build/libs/`. Open `build/reports/tests/test/index.html` for the test results. To run just the tests, replace `clean build` with `test`.

The build compiles against the named 26.3 client. It packages only the mod's own classes and resources. Keep downloaded game files, logs and local configuration out of commits. The wrapper's license and notices are under `gradle/wrapper/`.

## Where to start

- `Reading` decides when a launch is ready. `WaterCycle` prevents a brief loss of water contact from triggering another launch.
- `RiptideHud` registers Fabric events and shortcuts. `FlightController` coordinates the client ticks. `ElytraEquipment` handles equipment swaps.
- `Renderer` draws the ring and timing panel. `FlightHud` samples movement and draws the gauges. `LayoutScreen` handles dragging.
- `Settings` reads and writes the properties file. Keep its saved keys stable and add a migration test if you change a default.
- `HudOption` defines the settings rows. `OptionsScreen` lays them out in both menu styles.

The indicator texture is checked in. Run `java tools/MakeArt.java` from the project root only when changing the artwork.

## Check a change in game

Use a separate Fabric profile with Minecraft 26.3 and Fabric API. Put one copy of the built JAR in that profile's mods folder. Test flight changes over open water in a local world.

1. With fresh settings, hold a Riptide trident. Check the charge and surface cues without enabling any assists.
2. Open settings with **]**, switch menu styles, move both gauges and the panel, then change Minecraft's GUI scale. Reopen settings and check that the positions survived.
3. Equip an Elytra and use a main-hand Riptide trident. Try **Water + glide** through two water launches, opening inventory and chat between them. Check that the view lowers once per launch.
4. Try **Water only** and a rain-only launch. Confirm the glide angle stays under your control.
5. In separate sessions, sneak, fire an offhand rocket and land on dry ground. Each should stop Auto Fly. Check that the rocket is used only once and no input stays held.

For a bug report, include the smallest set of mods that reproduces the problem and the relevant `RiptideHUD` lines from `logs/latest.log`. Remove private messages, addresses and local file paths before posting.
