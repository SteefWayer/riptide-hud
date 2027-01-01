# Riptide HUD

**Minecraft Java 26.3 · Fabric · Client-side**

Hold down Use with a Riptide trident and swim toward the surface. The left arc shows how much charge you have. The right arc fills as you rise. **Release when both arcs turn green.** In rain, a full charge is enough.

![Riptide charge and water depth around the crosshair, with flight gauges on either side](docs/riptide.png)

## Install

1. Set up Minecraft 26.3 with Java 25, Fabric Loader 0.19.3 or newer, and Fabric API for 26.3.
2. Download the Riptide HUD `.jar` from **Releases**. Put it in your instance's `mods` folder, replacing any older copy. The server needs no installation.
3. Press **]** in game to open settings. Set the other shortcuts in **Options → Controls → Key Binds → Riptide HUD**. They start unbound.

Upgrading from 2.2.0? Keep `config/riptidehud.properties` to preserve your layout and settings.

## Set up the HUD

- **Aim** shows which way to tilt. The arrow becomes a diamond when you're within 2° of the selected pitch. Try the presets or pick a custom angle for your route.
- **Gauges** shows your Y level, horizontal speed in blocks per second, climb rate, heading and pitch. You can include X/Z coordinates and switch to total speed.
- **Move HUD** lets you drag the gauges away from a minimap or switch the timing ring to a movable panel. Select a gauge and use the arrow keys for fine adjustments.
- If you use Shoulder Surfing Reloaded, **Style → Follow shoulder** lets the ring follow its moving crosshair.
- **Use classic menu** switches from the journal to Minecraft's standard buttons.

| Aim settings | Moving the panel and gauges |
| --- | --- |
| ![Journal menu with launch pitch and glide options](docs/aim.png) | ![Layout editor with three movable displays](docs/layout.png) |

## Optional flight assists

All automation starts off on a fresh install. Check your server's rules before enabling it. Hiding the HUD leaves assists active.

For a water launch, equip a usable Elytra and hold a Riptide trident in your main hand. Face a clear stretch of water, then choose **Flight → Auto Fly → Start**. Auto Fly charges the trident, swims up, releases and opens the wings. You can also enable individual assists, including **Equip Elytra**, independently.

**Aim → Auto aim** controls pitch during Auto Fly.

| Setting | Camera behavior |
| --- | --- |
| Off | You control the camera throughout. |
| Water only | The camera tilts up in water. You control the glide. |
| Water + glide | The camera also tilts back down once after launch. **Flight → Glide pitch** defaults to 8° down. |

Rain alone never steers or swims up. Auto Fly keeps going through chat and the player inventory. **Sneak during play, fire a rocket, or land on dry ground to stop it.** Use **Stop assists** to turn off the standalone assists too. Watch your route, since Auto Fly cannot dodge obstacles.

## Development

[Build and test](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)

Paradise designed the features and tested the mod in game. ChatGPT generated and refactored the code and build scripts.
