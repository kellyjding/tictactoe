// Scratch-style block drawing, shared by the camera view and the program panel.

color typeColor(BlockType t) {
  switch (t.ordinal()) {
    case 0: return color(255, 171, 25);   // HAT     (Scratch "events" orange-yellow)
    case 1: return color(89, 192, 89);    // WIN     green
    case 2: return color(255, 102, 128);  // BLOCK   pink-red
    case 3: return color(76, 151, 255);   // CENTER  blue
    case 4: return color(153, 102, 255);  // CORNER  purple
    case 5: return color(15, 189, 140);   // EDGE    teal
    case 6: return color(207, 99, 207);   // RANDOM  magenta
    default: return color(150);           // UNKNOWN grey
  }
}

/**
 * A Scratch-like block: notch on top, bump underneath so blocks interlock; the hat
 * has a rounded cap instead of a notch. (x, y) is the top-left of the body.
 * alpha < 255 fades it (unreachable, hidden, outside the program area).
 */
void drawScratchBlock(float x, float y, float w, float h, BlockType t, String label,
                      float alpha, boolean glow, float textSz) {
  boolean hat = t == BlockType.HAT;
  color c = typeColor(t);
  if (glow) {
    stroke(255, 225, 40);
    strokeWeight(6);
    noFill();
    blockShape(x, y, w, h, hat);
  }
  stroke(lerpColor(c, color(0), 0.25), alpha);
  strokeWeight(1);
  fill(c, alpha);
  blockShape(x, y, w, h, hat);

  textFont(blockFont);
  textSize(textSz);
  textLeading(textSz + 2);
  textAlign(LEFT, CENTER);
  // faded blocks get dark text so the label stays readable on the pale fill
  if (alpha < 255) fill(lerpColor(c, color(0), 0.45), 220);
  else fill(255);
  text(label, x + 10, y + 2, w - 18, h - 4);
  textFont(uiFont);
}

void blockShape(float x, float y, float w, float h, boolean hat) {
  float r = 5, n0 = 14, nw = 26, nd = 6;  // corner radius, notch start, notch width, notch depth
  beginShape();
  if (hat) {
    vertex(x, y + r);
    bezierVertex(x, y - 14, x + 80, y - 18, x + 96, y);
  } else {
    vertex(x, y + r);
    quadraticVertex(x, y, x + r, y);
    vertex(x + n0, y);
    vertex(x + n0 + 5, y + nd);
    vertex(x + n0 + nw - 5, y + nd);
    vertex(x + n0 + nw, y);
  }
  vertex(x + w - r, y);
  quadraticVertex(x + w, y, x + w, y + r);
  vertex(x + w, y + h - r);
  quadraticVertex(x + w, y + h, x + w - r, y + h);
  vertex(x + n0 + nw, y + h);
  vertex(x + n0 + nw - 5, y + h + nd);
  vertex(x + n0 + 5, y + h + nd);
  vertex(x + n0, y + h);
  vertex(x + r, y + h);
  quadraticVertex(x, y + h, x, y + h - r);
  endShape(CLOSE);
}
