# Tangible Tic-Tac-Toe: input feasibility test

Physical blocks with reacTIVision fiducial markers form a program for a Tic-Tac-Toe bot.
This test measures whether the camera input is reliable enough to build on.

## Layout

```
TangibleTicTacToe/          Processing sketch (open TangibleTicTacToe.pde)
  *.pde                     UI only (camera view / simulated cards, board, program, status)
  *.java                    plain Java, no Processing: Game, Bot, ProgramParser, BlockSource, ...
  data/blocks.json          fiducial ID -> block type (several IDs per type allowed) + labels
  data/settings.json        program area, reading axis/flip, tolerances, debounce timings, robot symbol
tests/                      plain-Java tests (no libraries)
run_tests.sh                compiles the .java classes + tests with Processing's bundled JDK and runs them
```

## Run the tests

```bash
./run_tests.sh
```

## Playing

The camera sees two areas: a physical 3x3 **board** on the left, and the **program area** on
the right (the right half of the picture, `programArea` in `data/settings.json`).

| Marker IDs | What they are |
|---|---|
| 0-4 | X pieces: you play by putting one on the board each turn |
| 5 | on Max's turn (hat) |
| 6 | if Max can win on next turn, play winning square |
| 7 | if opponent can win on their next turn, play blocking square |
| 8 | if center is free, play center |
| 9 | if corner is free, play a random corner |
| 10 | if edge is free, play a random edge |
| 11 | play random square |

(Change them in `data/blocks.json`; each ID may be used once.)

- Put an X piece on a square. A faded O shows where Max would answer ("Max's plan").
  Slide your X to other squares, or change the blocks, and the plan updates. When you're
  happy, press **Lock in move**: your X counts and Max plays its O, chosen by the
  block program. O moves are shown on screen only (and as red circles on the camera view's
  grid); put any token on the real square if you like.
- If the program gives Max no move (no hat, or no block applies), Lock in move stays
  grey and says why; change the stack and the plan appears.
- The block that decided Max's move glows yellow in the program panel.
- The screen tells you if something is off: two Xs placed in one turn, an X missing, an X on
  top of an O, or two X pieces in one square.
- **Reset board** starts a new game: take the X pieces off the board and press it.
- Max reads its speech bubble aloud (macOS voice, set `maxVoice` in `data/settings.json`) and the game
  plays short beeps when you lock in, when the board goes wrong and when the game ends. **Mute** turns it off.

### Calibrate the board

The grey grid in the camera view shows where the sketch thinks the board is. To line it up
with your real board: put one X piece in the middle of square 1 (top left) and one in the
middle of square 9 (bottom right), with no other X pieces in view, then press
**Calibrate board**. The result is saved to `data/board.json`. Recalibrate whenever the
camera or the board moves.

Changes take about 0.8 s to register: 300 ms to join + 500 ms stable (see `data/settings.json`).

### Without a camera

Set `"source": "simulated"` in `data/settings.json` and restart. Drag X pieces from the grey
tray onto the grid and blocks into the blue program area. Right-click a piece or block to hide
it (one marker drops out); hold **H** to hide everything (a hand wave); **C** puts everything
back in the tray.

## Run with real markers (milestone 2)

Already installed on this Mac: the TUIO library (`~/Processing/libraries/TUIO`) and
reacTIVision 1.5.1 (`~/Applications/reacTIVision-1.5.1-mac64`).

1. **Print markers.** Open `~/Applications/reacTIVision-1.5.1-mac64/symbols/default.pdf`.
   Fiducials are numbered; you need IDs 0-11 (0-4 X pieces, 5-11 blocks; see the table above).
   About 3-4 cm per marker is a good start.
2. **Start reacTIVision** (`reacTIVision.app`). Allow camera access if macOS asks; if you
   denied it earlier, turn it on in System Settings > Privacy & Security > Camera.
   It is an Intel app, so macOS may offer to install Rosetta the first time.
   - Wrong camera (e.g. your iPhone via Continuity Camera)? Run `list_devices.app` in the same
     folder to see camera numbers, then set `<camera id="...">` in
     `reacTIVision.app/Contents/Resources/camera.xml` and restart reacTIVision.
   - In reacTIVision's window, markers it recognises get their ID drawn on them. If they
     don't, try more light, bigger markers, or holding them flatter to the camera.
3. **Run the sketch.** It starts on camera input (`"source": "tuio"` in `data/settings.json`).
   The text under the camera view says whether reacTIVision messages are arriving and how many
   frames per second.
4. **Calibrate the board** (see above), then build a stack in the program area: hat on top,
   blocks below it, in a column.

### If the layout looks wrong

- **Left and right swapped** (common with a laptop camera facing you): set `"mirrorX": true`.
- **Upside down**: set `"mirrorY": true`, or `"flip": true` to read the stack bottom-to-top.
- **Stack runs sideways**: set `"orderAxis": "horizontal"`.
- **Blocks are not joining the stack**: the program panel lists each left-out block and why.
  A block joins if it is below the hat and within `crossTolerance` (default 0.12, in
  normalized camera units 0..1) of the hat sideways. Blocks can be any distance apart
  (`maxGap` 1.0); lower `maxGap` if you want blocks to have to touch.
- **Blocks faded and ignored**: they are outside `programArea`. **X pieces faded**: they are
  off the grid; recalibrate the board.
- **Camera view squashed or stretched**: set `cameraWidth`/`cameraHeight` to reacTIVision's
  capture size (the `<capture>` line in its `camera.xml`).

Restart the sketch after editing `data/settings.json`.
