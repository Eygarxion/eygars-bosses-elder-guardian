# Changelog

## 1.0.2

- Fixed the glow in the guardian's eye and on the ultimate's orb showing up as pink missing-texture squares. Two textures were left out when the mod was split into three.

## 1.0.1

- Fixed the boss bar staying on screen and a second bar appearing when you came back. The bar is now taken down when the guardian's chunk unloads, when it stops being tracked for a player, and when its chunk stops ticking. Each player still gets the bar only near the guardian or inside its room.
- The guardian model is no longer drawn when it is outside the view, except while its beam or ultimate is active.
- The hitbox rig is loaded at startup instead of on the first frame a guardian appears, which removes a short freeze at that moment.
- The game now refuses to start with a clear message when the old combined *Return to New Bosses* mod is installed next to this one, instead of crashing during loading.
- Client-side effect state of guardians that are gone is dropped, and everything is cleared when leaving a world.
- Notes for complex mechanics are back in the code as short comments.
- The synced boss data is now defined from inside the boss class, so NeoForge no longer prints defineId warnings at startup.
- Java package and author renamed to com.eygarxion / Eygarxion.

## 1.0.0

- First standalone release, split out of *Return to New Bosses*.
