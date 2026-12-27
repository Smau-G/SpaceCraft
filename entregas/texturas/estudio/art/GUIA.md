# SpaceCraft art guide
Look: like vanilla Minecraft 1.21 drawn by the same hand. NOT realistic, NOT noisy, NOT photo-like. Beautiful is the goal.
- 16 px = 1 block, always. Never resize, blur, antialias or gradient-fill an image. Alpha is 0 or 255 (glass/glow veil excepted).
- Light from top-left. 4 to 7 tones per material, hue-shifted: shadows lean blue/violet, lights lean warm. Neighbouring tones close; one strong accent only.
- Pixels grouped in deliberate clusters (2 to 6 px). No lone random speckle except on sand. No pillow shading. No 1px checkerboard dithering.
- Blocks that tile must wrap with no seam and no feature so strong that it forms a visible grid over 8x8 blocks.
- Items: dark coloured outline (not black), diagonal pose where vanilla would, readable at 1x.
- Space tech family: pale warm-white hull (#E9E7E0 #CFCEC9 #A9ABAE #7C8088 #50555F #2F333D), ONE orange accent (#F08A2E, dark #B5561C, light #FFC066) and cyan light (#6FE3F0, dark #2A8FB0, light #D8FFFF). Rivets and panel lines are 1 px, with a lighter px on the edge facing the light.
- Never copy pixels from another mod or from vanilla. /tmp/van/assets/minecraft/textures has vanilla, for studying style only.
## Method
Write a python script in /home/user/art/tools/ (yours only, from px import *). Draw with ASCII grids and hand-placed pixels. Look at a big contact sheet (tools/sheet.py) then IN GAME, then grade 0-10 honestly on: reads at a glance / fits vanilla / shading / tiling or silhouette / beauty. Average under 8.5 = redraw and shoot again. Be harsh: a first draft is usually a 6.
## Files under /home/user/art/resources/assets/spacecraft/
blockstates/, models/block/, models/item/, textures/block|item|entity/ — vanilla 1.21.1 formats, namespace `spacecraft`.
Machines have blockstate props facing(north..west), lit(true/false). Textures ID_front, ID_front_on, ID_side, ID_top, ID_bottom.
Entity models: art_models/ID.json, format documented in /home/user/harness/src/main/java/art/harness/PropRenderer.java (box UV, integer cube sizes, y down, front is -z, ground y=24). Glow layer: textures/entity/ID_glow.png (transparent elsewhere, additive).
## Shooting in the real game
A real Minecraft is already running (flat grass world, surface block top is y=-60). `python3 -I`-less: `python3 tools/shoot.py myjob.json`. Resources reload on every job, no restart for texture/model/blockstate edits.
Job: {"commands":["tp @a X -58 Z"],"shots":[{"name":"a","commands":["setblock ..."],"pos":[eye x,y,z],"look":[x,y,z],"fov":50,"wait":25}]}
`commands` run first: use them ONLY to tp to your area (chunks must load); build in the first shot's `commands`. "screen":"inventory","hud":true shows items in the inventory (use /item replace entity @a container.N with spacecraft:x). /summon spacecraft:ID x y z {Rotation:[yaw,0f]} for entities; kill old ones first with /kill @e[type=spacecraft:ID].
Stay in your own X area. Job and shot names start with your prefix. Restart only if registry.json lacks an id: tools/restart.sh (rare; it stops everyone for 40 s). Keep job wall time short: 1 to 4 shots.
