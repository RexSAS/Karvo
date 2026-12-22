# Kevin

Kevin is the Karvo penguin. He follows the owner's pencil sketch of his head: a knit beanie with a braided band, big
goggles with two reflection bars, a strap, and a round beak under the lens. He comes out of powder snow, so he has no body.

| Pose | Where | File |
|---|---|---|
| **Idle** | Welcome (first open) | `kevin-idle.svg` |
| **Sleepy** | Empty pages (no lessons yet) | `kevin-sleepy.svg` |
| **Christmas** (`xmas`) | In place of Idle everywhere from 8 December to 6 January (`isChristmas`), and in announcements | `kevin-xmas.svg` |
| **Athletes** | Athletes switched on in Settings (a slalom course in his goggles) | `kevin-athletes.svg` |

`kevin.mjs` is the one drawing behind every export. Change Kevin there, then run:

```
node docs/mascot/kevin.mjs ../karvo-web/img
```

It writes the two SVG files here, the web copies, and the Android layers (`app/src/main/res/drawable/kevin_*.xml`).

## A new pose for announcements

Karvo 4.2 and later, and the iPhone app, download a pose they don't know, so it needs no app update:

1. Draw it in `kevin.mjs` (in `kevin(pose)`, like the others).
2. Run `node docs/mascot/kevin.mjs --news <pose> ../karvo-web`. It writes `kevin/<pose>.png` (his head, which the app
   moves) and `kevin/<pose>.svg` (for the iPhone) there, and `kevin-<pose>.svg` here. Push karvo-web.
3. Add it to `KEVINS` in `scripts/announcement-maker.html`.

Phones keep a drawing for as long as an announcement uses it: a changed drawing needs a new name. Karvo before 4.2, and a
phone that couldn't download it, show Idle.

Kevin moves very little: he comes up out of the snow, his head bobs, and the z's breathe while he sleeps. On Android,
`ui/components/Kevin.kt` stacks four still layers (snow behind, head, snow in front, z's) and only slides and fades
them. The SVG files carry their own CSS for the web. With animations turned off (Android "Remove animations",
`prefers-reduced-motion`) he is still.
