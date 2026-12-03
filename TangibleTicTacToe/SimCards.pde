// Camera view: board grid (X pieces), program area (blocks), and the simulated tray.

int trayY() { return CAM_Y + CAM_H + 24; }  // the tray sits below the camera view, so items there are "not seen"
final int TRAY_H = 320;

void setupSimCards() {
  BlockType[] order = {BlockType.HAT, BlockType.WIN, BlockType.BLOCK, BlockType.CENTER,
                       BlockType.CORNER, BlockType.EDGE, BlockType.RANDOM};
  int slot = 0;
  for (BlockType t : order) {
    List<Integer> ids = catalog.idsFor(t);
    if (!ids.isEmpty()) addTrayBlock(ids.get(0), slot++);
  }
  int unknownId = 99;
  while (catalog.isKnown(unknownId)) unknownId++;
  addTrayBlock(unknownId, slot);
  List<Integer> pieces = catalog.xPieceIds();
  for (int i = 0; i < pieces.size(); i++) {
    sim.addCard(pieces.get(i), toNormX(CAM_X + 30 + i * 50), toNormY(trayY() + 296));
  }
}

void addTrayBlock(int id, int slot) {
  float px = CAM_X + 140 + (slot % 2) * 280;
  float py = trayY() + 40 + (slot / 2) * 64;
  sim.addCard(id, toNormX(px), toNormY(py));
}

float camPX(float nx) { return CAM_X + nx * CAM_W; }
float camPY(float ny) { return CAM_Y + ny * CAM_H; }

/** Topmost simulated block or piece under the mouse. */
SimulatedBlockSource.Card simCardAt(float mx, float my) {
  List<SimulatedBlockSource.Card> cs = sim.cards();
  for (int i = cs.size() - 1; i >= 0; i--) {
    SimulatedBlockSource.Card c = cs.get(i);
    boolean piece = catalog.isXPiece(c.id);
    BlockShape b = piece ? null : shapeForId(c.id);
    if (piece) {
      if (abs(mx - camPX(c.x)) <= PIECE_PX / 2 && abs(my - camPY(c.y)) <= PIECE_PX / 2) return c;
    } else {
      float left = blockLeftPX(c.x);
      if (mx >= left && mx <= left + b.w * CAM_BLOCK_SCALE && abs(my - camPY(c.y)) <= b.h * CAM_BLOCK_SCALE / 2) return c;
    }
  }
  return null;
}

void drawCameraPanel() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("Camera view (" + source.name() + ")", CAM_X, CAM_Y - 8);
  drawButton(CALIB_X, CALIB_Y, CALIB_W, "Calibrate board", overCalibrate());

  stroke(150);
  strokeWeight(1);
  fill(255);
  rect(CAM_X, CAM_Y, CAM_W, CAM_H);

  // program area
  float ax0 = camPX(min(cfg.areaX0, cfg.areaX1)), ax1 = camPX(max(cfg.areaX0, cfg.areaX1));
  float ay0 = camPY(min(cfg.areaY0, cfg.areaY1)), ay1 = camPY(max(cfg.areaY0, cfg.areaY1));
  stroke(110, 150, 210);
  fill(232, 241, 255);
  rect(ax0, ay0, ax1 - ax0, ay1 - ay0);
  fill(90, 120, 180);
  textSize(11);
  textAlign(RIGHT, TOP);  // top-right, so a large board on the left can't cover it
  text("program area", ax1 - 4, ay0 + 3);

  // Everything seen by the camera is clipped to the camera view, so a board calibrated
  // right up to (or past) the picture's edge doesn't spill over the rest of the window.
  clip(CAM_X, CAM_Y, CAM_W, CAM_H);
  drawBoardGrid();
  drawStackGuide(ax0, ay0, ax1, ay1);

  if (source == sim) {
    noClip();  // the simulated tray is outside the camera view
    noStroke();
    fill(232);
    rect(CAM_X, trayY(), CAM_W, TRAY_H, 6);
    fill(110);
    textSize(11);
    textAlign(LEFT, BOTTOM);
    text("tray (outside the camera) - drag blocks to the program area, X pieces onto the board", CAM_X, trayY() - 3);
    for (SimulatedBlockSource.Card c : sim.cards()) drawCard(c);
  } else {
    drawTuioMarkers(markers);
  }
  drawTrackDots();
  drawOrderBadges();
  noClip();
  stroke(150);
  strokeWeight(1);
  noFill();
  rect(CAM_X, CAM_Y, CAM_W, CAM_H);
  if (source == sim) drawHelp();
  else drawTuioHelp(markers);
}

/** The physical board's grid as the camera sees it, with the squares read so far. */
void drawBoardGrid() {
  BoardArea b = boardArea;
  for (int sq = 1; sq <= 9; sq++) {
    int col = (sq - 1) % 3, row = (sq - 1) / 3;
    float cx0 = camPX(lerp(b.x0, b.x1, col / 3.0)), cx1 = camPX(lerp(b.x0, b.x1, (col + 1) / 3.0));
    float cy0 = camPY(lerp(b.y0, b.y1, row / 3.0)), cy1 = camPY(lerp(b.y0, b.y1, (row + 1) / 3.0));
    boolean hasX = boardReading != null && boardReading.committed.contains(sq);
    boolean hasO = match.oMoves().contains(sq);
    stroke(150, 150, 150);
    strokeWeight(1);
    fill(hasX && hasO ? color(255, 210, 200) : hasX ? color(225, 233, 255) : color(250, 250, 244));
    rect(min(cx0, cx1), min(cy0, cy1), abs(cx1 - cx0), abs(cy1 - cy0));
    fill(170);
    textSize(10);
    textAlign(LEFT, TOP);
    text(sq, min(cx0, cx1) + 3, min(cy0, cy1) + 2);
    boolean planned = sq == previewSquare();
    if (hasO || planned) {
      noFill();
      stroke(200, 60, 40, planned ? 70 : 170);
      strokeWeight(3);
      float d = min(abs(cx1 - cx0), abs(cy1 - cy0)) * 0.55;
      ellipse((cx0 + cx1) / 2, (cy0 + cy1) / 2, d, d);
    }
  }
  fill(120);
  textSize(11);
  float labelY = camPY(min(b.y0, b.y1)) - 2;
  if (labelY < CAM_Y + 14) {
    textAlign(LEFT, BOTTOM);
    text("board", camPX(min(b.x0, b.x1)) + 3, camPY(max(b.y0, b.y1)) - 3);
  } else {
    textAlign(LEFT, BOTTOM);
    text("board", camPX(min(b.x0, b.x1)), labelY);
  }
}

/** Shaded band showing where the next blocks must sit to join the hat's stack. */
void drawStackGuide(float ax0, float ay0, float ax1, float ay1) {
  if (!result.candidate.hasHat) return;
  ProgramBlock hat = result.candidate.blocks.get(0);
  noStroke();
  fill(255, 210, 0, 45);
  if (!cfg.horizontal) {
    float x0 = camPX(hat.x - cfg.crossTolerance), x1 = camPX(hat.x + cfg.crossTolerance);
    float y0 = cfg.flip ? ay0 : camPY(hat.y), y1 = cfg.flip ? camPY(hat.y) : ay1;
    rect(max(x0, ax0), y0, min(x1, ax1) - max(x0, ax0), y1 - y0);
  } else {
    float y0 = camPY(hat.y - cfg.crossTolerance), y1 = camPY(hat.y + cfg.crossTolerance);
    float x0 = cfg.flip ? ax0 : camPX(hat.x), x1 = cfg.flip ? camPX(hat.x) : ax1;
    rect(x0, max(y0, ay0), x1 - x0, min(y1, ay1) - max(y0, ay0));
  }
}

/** A block centered on a marker position (normalized coordinates). */
void drawBlockAt(float nx, float ny, int id, float alpha) {
  BlockShape b = shapeForId(id);
  float s = CAM_BLOCK_SCALE;
  drawBlock(b, blockLeftPX(nx), camPY(ny) - b.h * s / 2, s, alpha, false);
}

/** Blocks are left-aligned: the left edge sits a little left of the marker, so a stack of
 *  blocks with different widths lines up on the left like a Scratch script. */
final float BLOCK_ANCHOR_PX = 20;

float blockLeftPX(float nx) {
  return camPX(nx) - BLOCK_ANCHOR_PX;
}

float blockRightPX(float nx, int id) {
  return blockLeftPX(nx) + shapeForId(id).w * CAM_BLOCK_SCALE;
}

/** An X game piece centered on a marker position. */
void drawPieceAt(float nx, float ny, float alpha) {
  float px = camPX(nx), py = camPY(ny), r = PIECE_PX / 2;
  stroke(25, 55, 150, alpha);
  strokeWeight(1);
  fill(40, 80, 200, alpha);
  ellipse(px, py, PIECE_PX, PIECE_PX);
  stroke(255, alpha);
  strokeWeight(4);
  float k = r * 0.45;
  line(px - k, py - k, px + k, py + k);
  line(px - k, py + k, px + k, py - k);
}

void drawCard(SimulatedBlockSource.Card c) {
  if (catalog.isXPiece(c.id)) drawPieceAt(c.x, c.y, c.hidden ? 80 : 255);
  else drawBlockAt(c.x, c.y, c.id, c.hidden ? 80 : 255);
}

/** Per-marker state: green = counted, orange = appearing, grey = missing (held). */
void drawTrackDots() {
  noStroke();
  for (MarkerTracker.Track t : parser.tracks()) trackDot(t, blockRightPX(t.x, t.fid) + 8, camPY(t.y));
  for (MarkerTracker.Track t : boardReader.tracks()) trackDot(t, camPX(t.x) + PIECE_PX / 2 + 6, camPY(t.y) - PIECE_PX / 2);
}

void trackDot(MarkerTracker.Track t, float x, float y) {
  if (!t.joined) fill(255, 140, 0);
  else if (!t.seenNow) fill(150);
  else fill(40, 170, 60);
  ellipse(x, y, 9, 9);
}

/** Number each block in the current stack: H, 1, 2, ... */
void drawOrderBadges() {
  List<ProgramBlock> blocks = result.candidate.blocks;
  textSize(10);
  textAlign(CENTER, CENTER);
  for (int i = 0; i < blocks.size(); i++) {
    ProgramBlock b = blocks.get(i);
    float bx = blockLeftPX(b.x) - 10, by = camPY(b.y);
    stroke(255);
    strokeWeight(1);
    fill(40);
    ellipse(bx, by, 16, 16);
    fill(255);
    text(i == 0 ? "H" : str(i), bx, by - 1);
  }
}

void drawButton(int x, int y, int w, String label, boolean hover) {
  stroke(hover ? color(60, 110, 200) : color(150));
  strokeWeight(1);
  fill(hover ? color(232, 240, 255) : color(255));
  rect(x, y, w, BTN_H, 6);
  fill(hover ? color(40, 80, 170) : color(50));
  textAlign(CENTER, CENTER);
  textSize(13);
  text(label, x + w / 2, y + BTN_H / 2 - 1);
}

void drawHelp() {
  float y = trayY() + TRAY_H + 10;
  fill(70);
  textSize(12);
  textAlign(LEFT, TOP);
  textLeading(17);
  text("Drag an X piece onto the board grid, then press Lock in move. Blocks go in the blue program area.\n"
     + "Right-click a block or piece: hide it (dropout).   Hold H: cover everything.   C: all back to the tray.",
       CAM_X, y);
}
