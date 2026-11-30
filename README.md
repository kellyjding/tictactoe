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

Open `TangibleTicTacToe/TangibleTicTacToe.pde` in Processing 4 and press Run.

- You are X: click an empty square. The robot (O) answers about 0.7 s later, using the
  block program the camera sees. If its program gives it no move (no hat, or no block
  applies), it waits and says why; fix the stack and it moves.
- The block that decided the robot's move glows yellow in the program panel.
- **Reset board** (button above the board) starts a new game.

Program changes take about 0.8 s to commit: 300 ms to join + 500 ms stable (see `data/settings.json`).

### Without a camera

Set `"source": "simulated"` in `data/settings.json` and restart. Drag blocks from the grey
tray into the blue program area, one below the other under the hat. Right-click a block to
hide it (one marker drops out); hold **H** to hide all of them (a hand wave); **C** puts every
block back in the tray.

## Run with real markers (milestone 2)

Already installed on this Mac: the TUIO library (`~/Processing/libraries/TUIO`) and
reacTIVision 1.5.1 (`~/Applications/reacTIVision-1.5.1-mac64`).

1. **Print markers.** Open `~/Applications/reacTIVision-1.5.1-mac64/symbols/default.pdf`.
   Fiducials are numbered; use IDs 0-6 (HAT, WIN, BLOCK, CENTER, CORNER, EDGE, RANDOM; see
   `data/blocks.json`). About 3-4 cm per marker is a good start for a laptop camera.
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
4. **Build a stack** in the blue program area: hat on top, blocks below it, in a column.

### If the layout looks wrong

- **Left and right swapped** (common with a laptop camera facing you): set `"mirrorX": true`.
- **Upside down**: set `"mirrorY": true`, or `"flip": true` to read the stack bottom-to-top.
- **Stack runs sideways**: set `"orderAxis": "horizontal"`.
- **Blocks are not joining the stack**: the program panel lists each left-out block and why.
  A block joins if it is below the hat and within `crossTolerance` (default 0.12, in
  normalized camera units 0..1) of the hat sideways. Blocks can be any distance apart
  (`maxGap` 1.0); lower `maxGap` if you want blocks to have to touch.
- **Markers faded and ignored**: they are outside `programArea`; widen it (e.g. `"x1": 1.0`).

Restart the sketch after editing `data/settings.json`.
