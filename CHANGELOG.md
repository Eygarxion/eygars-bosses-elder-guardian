# Changelog

## 1.1.0

### Monument (new ones only)

- A new temple: a gate with the eye of the guardian above the door, a trident on its roof, corner towers, windows and a dome. It is built from the same blocks as before.
- The inside is a maze again. Two storeys of small rooms with narrow doors, blind doors and holes in the ceiling, different in every monument. Two dead ends hold the sponges.
- The eight gold blocks are walled in at the middle of the hall under the dome. The well that leads down to the guardian is in the heart of the maze and no longer next to the entrance.
- New room for the guardian, an octagon with a vault, 52 blocks wide instead of 120. Eight pillars stand around an open middle: long lanes for its dash between them, cover from the beam and from the light of the ultimate behind them.
- The monument takes far less room below the sea floor, about a tenth of what it was, so it cuts through fewer caves, mineshafts and other structures.
- It fits the sea floor. Sand and gravel lean against its walls, hills slope down to the platform instead of standing in its way, and steps lead from the gate to the ground where the sea is deeper.
- Generating one is much faster.

### Tridents

- The guardian calls four tridents of its own instead of vanilla ones. They are two and a half times as long, with an eye in the crosspiece, and they glow a little in dark water.
- They take shape in a wide fan in front of it and stand there upright for a moment, so you can see them before they tip over and fly, one after another. They stick in the wall they hit.
- `tridentCount` and damage work as before.

### Animations

- Every movement is new: hovering, swimming, both claws, tail, dash, tridents, beam. The tail swings on its own weight, a blow starts in the hips, the arms lie against the body while it swims.
- The tail strike sweeps the whole space behind the guardian. Before, it could pass over somebody who stood right there.

## 1.0.3

- The top ten blocks and the corners of the arena are no longer a safe spot. The guardian lost its target there, dropped its ultimate and healed.
- The eye no longer stays lit after the beam kills its target.
- With `enabled` off and `customMonument` on, the monument gets a vanilla Elder Guardian instead of none.
- `maxHealth` above 1024 now works. The game capped it silently before. A boss saved with such a setting comes back with the health it had, not refilled.
- The trident follows the `doMobLoot` game rule.
- Hitbox state from the previous world is no longer picked up after switching worlds.
- The bright trail of the boss bar shrinks at the same speed at any frame rate.
- The beam is as bright in front of open water as in front of solid ground. Color, width and shape are the same, and it still doesn't show through walls.
- Outside its arena the guardian turns back when a dash reaches the water surface. In the open sea it used to shoot high into the air. Dashes inside the arena are unchanged.
- An Elder Guardian renamed with a name tag keeps the custom boss bar and shows its name on it.
- New look: a new model, texture and animations. The guardian has broad layered armor, an armored eye socket with lids, larger claws, hip and dorsal fins and a tail that grows out of its hips.
  - The eye shows what is coming. It is calm in the water, opens wide while the beam charges and narrows to a slit when it fires. Gold light gathers in the seams of the armor before the beam and the ultimate.
  - The body takes part in every attack: it leans into claw blows, spreads its arms against the recoil of the beam and raises them for the ultimate.
  - Small turquoise lights glow on the fins and between the plates.
  - Health, damage, speed, reach, attack timing and hitbox sizes are the same.
  - Resource packs that retexture the old guardian don't fit the new model.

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
