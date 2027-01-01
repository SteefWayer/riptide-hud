# Changelog

## 2.2.1

For Minecraft Java 26.3 with Fabric. Replace the old JAR and keep `config/riptidehud.properties`. Existing key bindings carry over.

- Fixed a settings issue where a malformed on/off value could silently turn off a feature. Invalid values now use that feature's default.
- Separated water launch timing, Elytra handling and the settings menu from the client event code. The menu now reuses its option definitions.
- Added a Gradle wrapper, automated builds and 16 tests for timing, settings and repeated launches.

## 2.2.0

- Added independently movable flight and navigation gauges for height, speed, climb, heading, pitch and optional coordinates.
- Added **Water + glide** to lower the camera after a water launch. **Water only** leaves the glide angle to the player.
- Kept Auto Fly running through chat and the player inventory. Using a firework or landing on dry ground ends the session.
