// The committed program as a Scratch-style script, plus the status line.

void drawProgramPanel() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("Program", PROG_X, PROG_Y - 8);

  Program p = result.committed;
  float y = PROG_Y + 20;  // room for the hat's rounded cap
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

  float bx = PROG_X + 22, bw = 290, bh = 46;
  int fired = firedIndex();
  for (int i = 0; i < p.blocks.size(); i++) {
    ProgramBlock b = p.blocks.get(i);
    boolean faded = b.unreachable || b.extraHat;
    drawScratchBlock(bx, y, bw, bh, b.type, b.label, faded ? 90 : 255, i == fired, 13);

    fill(150);
    textAlign(LEFT, CENTER);
    textSize(11);
    if (i > 0) text(i, PROG_X + 4, y + bh / 2);
    float nx = bx + bw + 8;
    textAlign(LEFT, TOP);
    text("id " + b.fid, nx, y + 6);
    String note = b.unreachable ? "unreachable" : b.extraHat ? "extra hat" : i == fired ? "fired" : "";
    fill(i == fired ? color(30, 120, 50) : color(150, 90, 40));
    text(note, nx, y + 22);
    y += bh;
  }
  y += 16;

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
