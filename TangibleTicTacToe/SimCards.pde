// Camera view, plus simulated blocks you can drag when "source" is "simulated".

final int TRAY_Y = CAM_Y + CAM_H + 24;  // tray sits below the camera view, so blocks there are "not seen"

void setupSimCards() {
  BlockType[] order = {BlockType.HAT, BlockType.WIN, BlockType.BLOCK, BlockType.CENTER,
                       BlockType.CORNER, BlockType.EDGE, BlockType.RANDOM};
  int i = 0;
  for (BlockType t : order) {
    List<Integer> ids = catalog.idsFor(t);
    if (!ids.isEmpty()) addTrayCard(ids.get(0), i++);
  }
  int unknownId = 99;
  while (catalog.isKnown(unknownId)) unknownId++;
  addTrayCard(unknownId, i);
}

void addTrayCard(int id, int slot) {
  float px = CAM_X + 93 + (slot % 3) * 187;
  float py = TRAY_Y + 34 + (slot / 3) * 56;
  sim.addCard(id, toNormX(px), toNormY(py));
}

float camPX(float nx) { return CAM_X + nx * CAM_W; }
float camPY(float ny) { return CAM_Y + ny * CAM_H; }

void drawCameraPanel() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("Camera view (" + source.name() + ")", CAM_X, CAM_Y - 8);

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
  textAlign(LEFT, TOP);
  text("program area", ax0 + 4, ay0 + 3);

  drawStackGuide(ax0, ay0, ax1, ay1);

  if (source == sim) {
    noStroke();
    fill(232);
    rect(CAM_X, TRAY_Y, CAM_W, 172, 6);
    fill(110);
    textSize(11);
    textAlign(LEFT, BOTTOM);
    text("tray (outside the camera) - drag blocks up into the program area", CAM_X, TRAY_Y - 3);
    for (SimulatedBlockSource.Card c : sim.cards()) drawCard(c);
  } else {
    drawTuioMarkers(markers);
  }
  drawTrackDots();
  drawOrderBadges();
  if (source == sim) drawHelp();
  else drawTuioHelp(markers);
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
void drawBlockAt(float nx, float ny, int id, float alpha, String suffix) {
  float w = CARD_W * CAM_W, h = CARD_H * CAM_H;
  drawScratchBlock(camPX(nx) - w / 2, camPY(ny) - h / 2, w, h, catalog.typeOf(id),
                   catalog.labelFor(id) + suffix, alpha, false, 11);
}

void drawCard(SimulatedBlockSource.Card c) {
  drawBlockAt(c.x, c.y, c.id, c.hidden ? 80 : 255, c.hidden ? " (hidden)" : "");
}

/** Per-marker parser state: green = in program, orange = appearing, grey = missing (held). */
void drawTrackDots() {
  noStroke();
  for (ProgramParser.Track t : parser.tracks()) {
    if (!t.joined) fill(255, 140, 0);
    else if (!t.seenNow) fill(150);
    else fill(40, 170, 60);
    ellipse(camPX(t.x) + CARD_W * CAM_W / 2 + 8, camPY(t.y), 9, 9);
  }
}

/** Number each block in the current stack: H, 1, 2, ... */
void drawOrderBadges() {
  List<ProgramBlock> blocks = result.candidate.blocks;
  textSize(10);
  textAlign(CENTER, CENTER);
  for (int i = 0; i < blocks.size(); i++) {
    ProgramBlock b = blocks.get(i);
    float bx = camPX(b.x) - CARD_W * CAM_W / 2 - 10, by = camPY(b.y);
    stroke(255);
    strokeWeight(1);
    fill(40);
    ellipse(bx, by, 16, 16);
    fill(255);
    text(i == 0 ? "H" : str(i), bx, by - 1);
  }
}

void drawHelp() {
  float y = TRAY_Y + 182;
  fill(70);
  textSize(12);
  textAlign(LEFT, TOP);
  textLeading(17);
  text("Drag blocks into the blue program area, one below the other under the hat.\n"
     + "Right-click a block: hide it (simulated dropout).   Hold H: cover all markers.\n"
     + "Dots: green = in program, orange = appearing, grey = missing.   C: all blocks back to the tray.",
       CAM_X, y);
}
