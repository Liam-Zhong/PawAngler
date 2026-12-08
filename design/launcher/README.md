# Launcher icon

A paw whose pad is drawn as a looping script stroke (supplied artwork, vectorised with potrace; 108 x 108 dp canvas).

- Foreground: one filled path, linear gradient `#B85D23` -> `#7B2E0C` (top-left to bottom-right).
- Background: radial gradient `#FFF2D4` (centre) -> `#FDD595` (edge).
- Size: the glyph is 39.7 x 45 dp, i.e. 55% x 62.5% of the visible 72 dp window, centred on its bounding box. Its corners stay well inside the 66 dp circular safe zone.
- `res/drawable/ic_launcher_{background,foreground,monochrome}.xml` share this geometry; `res/mipmap-anydpi/` wires them up. The monochrome layer is the same path in solid black (themed icons).
- `ic_launcher.svg` is the full 108 dp master; `ic_launcher_512.png` and `res/drawable-nodpi/pawangler_about_icon.png` are the 72 dp visible window rendered at 512 px (the About screen rounds it itself).
