// The committed program as a Scratch-style script, plus the status line.

void drawProgramPanel() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("Program", PROG_X, PROG_Y - 8);

  Program p = result.committed;
  float y = PROG_Y;
  if (!p.hasHat) {
    stroke(220, 170, 160);
    strokeWeight(1);
    fill(255, 240, 236);
    rect(PROG_X, PROG_Y, PROG_W, 60, 6);
    fill(160, 50, 30);
    textSize(13);
    textAlign(LEFT, TOP);
    text("No hat block. Put \"" + catalog.label(BlockType.HAT) + "\" at the top of the stack. The robot will not move.",
         PROG_X + 10, PROG_Y + 10, PROG_W - 20, 50);
    y = PROG_Y + 80;
  }

  // Lay the script out like Scratch: blocks snapped together, scaled to fit the panel.
  ArrayList<BlockShape> shapes = new ArrayList<BlockShape>();
  float total = 12 + 6, maxW = 0;  // hat cap + last tab
  for (ProgramBlock b : p.blocks) {
    BlockShape sh = shapeFor(b.type, b.label);
    shapes.add(sh);
    total += sh.h;
    maxW = max(maxW, sh.w);
  }
  int reasonsRoom = result.looseReasons.isEmpty() ? 30 : 40 + 48 * min(3, result.looseReasons.size());
  float availH = height - 40 - reasonsRoom - PROG_Y;
  float sc = 0.85;
  if (total > 0) sc = min(sc, availH / total);
  if (maxW > 0) sc = min(sc, (PROG_W - 82) / maxW);

  float bx = PROG_X + 20, notesX = PROG_X + PROG_W - 56;
  int fired = firedIndex();
  if (!shapes.isEmpty()) y += 12 * sc + 2;
  for (int i = 0; i < p.blocks.size(); i++) {
    ProgramBlock b = p.blocks.get(i);
    BlockShape sh = shapes.get(i);
    boolean faded = b.unreachable || b.extraHat;
    drawBlock(sh, bx, y, sc, faded ? 100 : 255, i == fired);

    float rowMid = y + min(sh.h, 52) * sc / 2;  // middle of the top bar
    fill(150);
    textAlign(LEFT, CENTER);
    textSize(11);
    if (i > 0) text(i, PROG_X + 2, rowMid);
    textAlign(LEFT, TOP);
    text("id " + b.fid, notesX, rowMid - 14);
    String note = b.unreachable ? "unreachable" : b.extraHat ? "extra hat" : i == fired ? "fired" : "";
    fill(i == fired ? color(30, 120, 50) : color(150, 90, 40));
    text(note, notesX, rowMid + 1);
    y += sh.h * sc;
  }
  y += 18;

  if (!result.looseReasons.isEmpty()) {
    fill(150, 90, 40);
    textAlign(LEFT, TOP);
    textSize(13);
    text("Seen but not in the stack:", PROG_X, y);
    y += 20;
    textSize(12);
    textLeading(15);
    for (String r : result.looseReasons) {
      text("- " + r, PROG_X, y, PROG_W, 48);
      y += 48;
      if (y > height - 90) break;
    }
  }

  if (!result.stable && y < height - 70) {
    fill(150, 100, 0);
    textAlign(LEFT, TOP);
    textSize(12);
    text("Settling: the new order takes effect in " + result.msUntilCommit + " ms", PROG_X, y + 4);
  }
}

void drawStatusBar() {
  int h = 30, y = height - h;
  noStroke();
  fill(result.stable && result.committed.hasHat ? color(220, 240, 222) : color(255, 236, 210));
  rect(0, y, width, h);
  fill(30);
  textAlign(LEFT, CENTER);
  textSize(13);
  String st = result.status();
  if (source == tuio && tuio.problem() != null) st = "camera: " + tuio.problem() + " | " + st;
  text("Status: " + st, 12, y + h / 2);
  if (millis() < flashUntil) {
    noStroke();
    fill(255, 244, 200);
    rect(0, y - 32, width, 32);
    fill(120, 70, 10);
    textAlign(LEFT, CENTER);
    text(flashText, 12, y - 16);
  }
  if (!configErrors.isEmpty()) {
    fill(190, 30, 30);
    textAlign(LEFT, BOTTOM);
    textSize(12);
    text("Config: " + String.join("  |  ", configErrors), 12, y - 4);
  }
}
