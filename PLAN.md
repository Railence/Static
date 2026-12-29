# Static: project plan (save file)

Saved 25 Dec 2026. Plan approved. Stage 1 builds on GitHub (Railence/Static, Releases page). Stage 1 tested OK. Stage 2 (v0.2.0) builds, not yet tested on a device.
If this chat runs out, send this zip in a new chat and say "continue Static".

## 1. What you asked for
- A Minecraft Java mod called **Static**, for **26.3 + Fabric**, made for phones and tablets.
- A floating ball you can slide around. Tap it to open a menu.
- Also open the menu with a key (keybind).
- Blue-ish style with white accent.
- Should work on any mobile Java launcher.
- Many QoL (quality of life = comfort) features.
- You are a beginner: simple words, complete files.

## 2. Things you need to know first
- **The ball during gameplay:** while you walk around, the game locks the camera and usually does not know where your finger is. So a mod ball probably cannot be tapped or dragged then. It can in menus (pause, inventory, chat).
- **Launchers:** 26.3 changed its input system (GLFW to SDL3). A launcher must be able to start 26.3, and some may not yet. A mod cannot fix that.
- **Testing:** Claude cannot run your launcher. You test, and send screenshots or the log file.
- **Building:** Claude's workspace cannot download Minecraft or Fabric. The plan is to build the mod file (.jar) free on GitHub. You need a GitHub account.

## 3. Ways to do the ball
| Way | How it works | Downside |
|---|---|---|
| **A (recommended)** | Ball works in menus. In gameplay, a launcher on-screen button set to Right Shift opens Static. | One extra launcher button. |
| B | A button "frees" the pointer during play so you can touch the ball. | Still needs a button, stops camera control, may differ per launcher. |

## 4. Features
**Video:** render distance, simulation distance, brightness, fullbright (brighter than normal), FOV (view width), max FPS, clouds, particles, entity distance, "FPS boost" preset.

**Static settings:** ball opacity, ball size, lock in place, hide/show ball, snap to screen edge, reset position, menu size, keybind.

**Screen info (HUD):** FPS, coordinates, direction, ping, in-game time, armor and tool durability, potion timers. Each on/off and movable.

**Comfort:** zoom, toggle sprint, toggle sneak, death location, saved waypoints, low-durability warning, volume sliders, favorites page.

Not included: cheats (x-ray, reach, auto-attack). They get players banned.

Note: on servers, the server limits render and simulation distance.

## 5. Stages (each one gives a working version)
1. Empty mod that builds and loads. Proves your launcher works.
2. Ball + blue/white menu + keybind.
3. Video sliders.
4. Static settings, saved after restart.
5. HUD.
6. Comfort features.
7. Polish and testing on more launchers.

## 6. Technical notes (for Claude)
- MC 26.3, Java 25.
- Client-side only. Versions: Loom 1.20-SNAPSHOT, Loader 0.20.1, Fabric API 0.170.0+26.3, Gradle 9.9.4. Mod id `static`; Java package `dev.staticmod` ("static" is a reserved Java word).
- Use only Minecraft's own screen/input code. No direct SDL calls and no native libraries, for launcher compatibility.
- Build with GitHub Actions.
- Separate project from BotCore.

## 7. Needed from you
- [x] Test devices: Samsung A16 5G (DroidBridge, opens 26.3), iPad 11
- [x] Plan OK (ball way A)
- [x] GitHub repo Railence/Static

## 8. Progress (read this first when continuing)
- Repo: Railence/Static. Pushing to main builds the jar and publishes it on the Releases page (tag build-N).
- Stage 1 and 2: tested OK on Samsung A16 5G, DroidBridge.
- 0.2.1: bigger touch area, in-game ball, nicer menu. User could not move or open the ball in game.
- 0.3.0: Right Shift opens "ball mode" (BallScreen): camera frozen, drag or tap the ball. NOT yet tested.
- 0.4.0: ball mode removed; Right Shift opens menu; in-game ball touch read from SDL fingers (works only if the launcher provides them; menu header shows "Direct touch: on / not detected"); flatter design. NOT yet tested.
- If not detected: TouchController proxy protocol (env TOUCH_CONTROLLER_PROXY_SOCKET) is the other known route; DroidBridge support unknown.
- 0.4.0 tested: ball could not be touched in game.
- 0.5.0: DroidBridge starts a finger-input socket only if a mod looks like TouchController (jar name or "touchcontroller" in fabric.mod.json; ours has it in the description). Touch.java connects to abstract socket $TOUCH_CONTROLLER_PROXY_SOCKET via Java FFM. Side effect in DroidBridge while on: screen tap/hold gestures are off in game, look only on right side; buttons still work. Do not install the real TouchController together with Static. NOT yet tested.
- 0.5.0 tested: direct touch works. Bugs: camera moved with ball, camera glitchy, ball grabbed by a passing look finger.
- 0.5.1: Static steers the camera itself from the fingers (mixin on MouseHandler: handleAccumulatedMovement, turnPlayer). Ball only grabbed by a finger that lands on it; multi-touch. NOT yet tested.
- Versions: x.y.Z = bug fix, x.Y.0 = new feature. Goal 1.0.0: playable, a few features, no known bugs.
- 0.5.1 tested: works well, but tapping the hotbar did nothing.
- 0.5.2: hotbar tapping added; finger look goes through vanilla mouse movement. NOT yet tested.
- 0.5.2 tested OK, but look speed was slow.
- 0.5.3: menu no longer pauses; look speed uses DroidBridge's camera sensitivity, plus a Look speed setting in the Static tab. NOT yet tested.
- 0.5.3: still slow. User dislikes the custom slider; any future one must match vanilla. DroidBridge camera sensitivity 140.
- 0.5.4: slider removed; speed = finger screen pixels x DroidBridge camera multiplier (divides out resolution scale). Static tab shows the values read. NOT yet tested.
- 0.5.4 tested OK.
- 0.6.0: Video tab sliders (render, simulation, brightness) using vanilla options. Tested OK.
- 0.6.1: tap to use and hold to break while finger input is on, follows DroidBridge gesture setting (TapGestures.java). Tested OK.
- 0.7.0: new light blue glass menu (ui/ package, plain Java), 8 tabs, HUD layout editor frame, shared settings, tapping/camera only on DroidBridge. Preview and checks: tools/Preview.java. On device: 3-4 fps with the menu open, dark outside a world.
- 0.7.1: corners come from textures/gui/shapes.png (ui/Atlas.java, tools/MakeAtlas.java) instead of ~8000 fills per frame; panorama behind the menu outside a world. Not yet tested.
- 1.0.0: Home tab (banner with live FPS/ping/time), new HUD (icons, item durability bars, Glass/Solid/Clear styles), menu animations, HUD refresh 5x a second and cached settings. User skipped the long play test.
- 0.9.1: trimmed to 7 tabs for quick access (user: only settings worth changing fast). Do not add rarely used settings.
- 0.9.0: 10 tabs (ui/Page.java), every row works (GameOptions.java), star pinning, HUD items in game (GameHud.java), ball settings, FPS presets. Not yet tested.
- 0.8.0: user's own logo (branding/logo-source.png) on a round ball and mod icon; primary/secondary colours with wheel; menu move/resize screen. Not yet tested.
- 0.7.2: official logo (tools/make_logo.py, branding/): mod icon, ball and menu header. Not yet tested.
- Next: test 0.9.1, then 0.8.0 ball settings. Other launchers after 1.0.0.
- Later idea: a Horizon PE (Rust) version.
- User: beginner; simple English, one question at a time.

## 9. Version 1.4.0: the big UI update (27 Dec, done, waiting for phone test)
Source: the user pasted a design brief (dark blue/white/black, premium, smooth, UI sounds, light on FPS).
Design: shapes from the logo (cut corners, 45 degree slants, streaks), Chakra Petch font (TTF, OFL),
own synthesized sounds with on/off + volume, short time-based animations with an off switch,
rail on the left, hairline rows instead of cards, no blur. Keep: menu size slider, locking sliders with
dots and arrows, Minecraft setting names, colour picker, everything that already works.
Horizon cannot run Fabric Java mods, so it is not a target.

- 1.4.1 (27 Dec): user disliked the custom font and found 1.4.0 too flat. Now Minecraft's own font, gradients, drifting light and streaks, setting cards, glows. Preview video: `java -cp out/classes Preview film`, then ffmpeg on out/film.
- 1.4.2 (28 Dec): pop-up stays open after the hold (PopupTaps ignores the lift of the opening finger and taps on the ball); colourful pop-up buttons with icons.

## 1.4.3 HUD restyle
- Text boxes: bright value, quiet unit/axis names (X Y Z). Armor is a vertical list with uses left and bars (ui/Hud.java). Held START y is 0.82.

## 1.5.0 HUD editor
- Six styles (default Tile; setting key is now hud.look), per box: size 50-200, style, colour (incl. rainbow), show/hide; armor list/row and uses/percent/none.
- Editor: tap a box for its panel, drag to move, snap Off/Lines/Fine Grid/Big Grid, Use For All, Reset All (asks twice).

## 1.6.0 Shortcuts
- 8 slots (ui/Shortcuts.java): send message/command, type in chat, press key; {coords} {x} {y} {z}; 1 s between sends; never repeats.
- Ball pop-up has a Shortcuts button (ShortcutScreen); new Shortcuts tab; ShortcutEditScreen uses vanilla widgets.
- Screen buttons are HUD boxes s1..s8 (HUD editor places/styles them); PlayTouch gives them their own finger.

## 1.7.0 Shortcut editor
- Screen buttons are 44x44 tiles, auto centred row at the top until dragged (keys x2/y2/size2).
- ui/ShortcutEditor.java: list + settings, delete (asks twice), duplicate, key picker; vanilla EditBox only for typing (no frame). "Nothing" type gone.

## 1.8.0 Oxanium font
- User picked Oxanium (from Barlow, Poppins, Oxanium, Rajdhani) to replace Minecraft's font in all of Static's own screens and HUD. OFL, assets/static/font (one JSON per GUI scale 1-4, text size 10, headings 15; Minecraft's font fills missing letters).
- The shortcut editor's text fields are hidden EditBoxes; ShortcutEditor.typing() writes their text and typing line.
- Vanilla chat (Type shortcuts) stays in Minecraft's font.

## 1.9.0 Virtual mouse (DroidBridge)
- DroidBridge's TouchControlsOverlay.dispatchTouchEvent goes to dispatchTouchControllerHybridEvent for mods like ours and never reaches its virtual mouse.
- VirtualMouse + ui/Trackpad: when prefs say virtual_mouse_enabled and a screen is open, finger events drive the cursor (slide, tap, hold-then-slide), launcher mouse events made by those fingers are cancelled, own arrow drawn. Speed follows virtual_mouse_speed_percent.
- DroidBridge may still draw its own unmoving crosshair in the middle. Not tested on a phone.

## 1.10.0 As DroidBridge does it
Rule from the user: touch and mouse must be vanilla / DroidBridge's original or a 1:1 behaviour copy.
- Virtual mouse: moves with every finger movement, tap clicks, no hold-to-drag (original has none; use the launcher's Mouse Left button, which keeps working).
- Cursor: CursorLook reads the style/size settings and loads crosshair/dot/arrow PNG from the installed APK (or the custom file); drawn look-alike if it cannot. Nothing of DroidBridge's is shipped (its repo has no reuse licence).
- Breaking that has started keeps going while looking around. Hotbar: slide between slots, double tap to offhand.
