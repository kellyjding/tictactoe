// Scratch-style blocks, drawn to match the reference design. Shapes are defined in
// "block units" (the reference SVG's pixels) and scaled when drawn.
//   hat:   yellow cap, "on robot's turn"
//   if:    orange C block "if <condition> then", holding the action as an inner block
//   stack: plain block, e.g. "play random square"
// Labels of the form "if <condition>, <action>" (data/blocks.json) become if blocks.

final color HAT_FILL = #F5C242, IF_FILL = #F3AF43;
final float BLOCK_TEXT = 15;          // text size in block units
final float CAM_BLOCK_SCALE = 0.5;    // blocks in the camera view are drawn at half size
final int HAT_KIND = 0, IF_KIND = 1, STACK_KIND = 2;

color typeColor(BlockType t) {
  switch (t.ordinal()) {
    case 0: return #F5C242;  // HAT
    case 1: return #ED7082;  // WIN
    case 2: return #74BE65;  // BLOCK
    case 3: return #5F95F8;  // CENTER
    case 4: return #9268F7;  // CORNER
    case 5: return #71AFD2;  // EDGE
    case 6: return #C169C9;  // RANDOM
    default: return #9AA0A6; // UNKNOWN
  }
}

color darker(color c) {
  return lerpColor(c, color(0), 0.17);
}

class BlockShape {
  int kind;
  BlockType type;
  String text, cond, action;
  float w, h;            // body size in block units (hat cap above and bottom tab below are extra)
  float hexEnd, thenX;   // if blocks: where the condition ends and "then" starts
  float innerW;          // if blocks: width of the inner action block
}

/** "if center is free, play center" -> {"center is free", "play center"}; otherwise null. */
String[] splitIf(String label) {
  String l = label.trim();
  if (!l.toLowerCase().startsWith("if ")) return null;
  int comma = l.indexOf(", ");
  if (comma < 0) return null;
  return new String[] { l.substring(3, comma).trim(), l.substring(comma + 2).trim() };
}

BlockShape shapeFor(BlockType t, String label) {
  textFont(blockFont);
  textSize(BLOCK_TEXT);
  BlockShape s = new BlockShape();
  s.type = t;
  s.text = label;
  String[] parts = t == BlockType.HAT || t == BlockType.UNKNOWN ? null : splitIf(label);
  if (t == BlockType.HAT) {
    s.kind = HAT_KIND;
    s.w = max(116, 16 + textWidth(label) + 22);
    s.h = 40;
  } else if (parts != null) {
    s.kind = IF_KIND;
    s.cond = parts[0];
    s.action = parts[1];
    s.hexEnd = 58 + textWidth(s.cond) + 6;
    s.thenX = s.hexEnd + 26;
    s.innerW = textWidth(s.action) + 34;
    s.w = max(s.thenX + textWidth("then") + 15, 16 + s.innerW + 24);
    s.h = 118;
  } else {
    s.kind = STACK_KIND;
    s.w = max(60, textWidth(label) + 34);
    s.h = 40;
  }
  textFont(uiFont);
  return s;
}

BlockShape shapeForId(int id) {
  return shapeFor(catalog.typeOf(id), catalog.labelFor(id));
}

/**
 * Draw a block with the top-left of its body at screen (x, y), scaled by s.
 * alpha < 255 fades it (unreachable, hidden, ignored); glow outlines it in yellow.
 */
void drawBlock(BlockShape b, float x, float y, float s, float alpha, boolean glow) {
  pushMatrix();
  translate(x, y);
  scale(s);
  color main = b.kind == HAT_KIND ? HAT_FILL : b.kind == IF_KIND ? IF_FILL : typeColor(b.type);
  if (glow) {
    noFill();
    stroke(255, 215, 30);
    strokeWeight(7 / s);
    outline(b);
  }
  strokeWeight(1 / s);
  fill(main, alpha);
  stroke(darker(main), alpha);
  outline(b);
  color inner = typeColor(b.type);
  if (b.kind == IF_KIND) {
    fill(inner, alpha);
    stroke(darker(inner), alpha);
    hexPath(b.hexEnd);
    stackPath(16, 52, b.innerW, 40);
  }

  textFont(blockFont);
  textSize(BLOCK_TEXT);
  textAlign(LEFT, BASELINE);
  if (b.kind == HAT_KIND) {
    labelFill(main, alpha);
    text(b.text, 16, 25);
  } else if (b.kind == STACK_KIND) {
    labelFill(main, alpha);
    text(b.text, 16, 25);
  } else {
    labelFill(main, alpha);
    text("if", 16, 31);
    text("then", b.thenX, 31);
    labelFill(inner, alpha);
    text(b.cond, 58, 31);
    text(b.action, 32, 77);
  }
  textFont(uiFont);
  popMatrix();
}

/** White text, or dark text on a faded block so it stays readable. */
void labelFill(color bg, float alpha) {
  if (alpha < 255) fill(lerpColor(bg, color(0), 0.45), 230);
  else fill(255);
}

void outline(BlockShape b) {
  if (b.kind == HAT_KIND) hatPath(b.w);
  else if (b.kind == IF_KIND) ifPath(b.w);
  else stackPath(0, 0, b.w, b.h);
}

/** Plain block: notch on top, tab underneath. */
void stackPath(float ox, float oy, float w, float h) {
  beginShape();
  vertex(ox, oy + 4);
  quadraticVertex(ox, oy, ox + 4, oy);
  vertex(ox + 16, oy);
  vertex(ox + 20, oy + 4);
  vertex(ox + 32, oy + 4);
  vertex(ox + 36, oy);
  vertex(ox + w - 4, oy);
  quadraticVertex(ox + w, oy, ox + w, oy + 4);
  vertex(ox + w, oy + h - 4);
  quadraticVertex(ox + w, oy + h, ox + w - 4, oy + h);
  vertex(ox + 36, oy + h);
  vertex(ox + 32, oy + h + 4);
  vertex(ox + 20, oy + h + 4);
  vertex(ox + 16, oy + h);
  vertex(ox + 4, oy + h);
  quadraticVertex(ox, oy + h, ox, oy + h - 4);
  endShape(CLOSE);
}

/** Hat: rounded cap rising 12 units above the body, tab underneath. */
void hatPath(float w) {
  beginShape();
  vertex(0, 16);
  bezierVertex(0, 0, 22, -12, 52, -12);
  bezierVertex(78, -12, 90, 0, 108, 0);
  vertex(w - 4, 0);
  quadraticVertex(w, 0, w, 4);
  vertex(w, 36);
  quadraticVertex(w, 40, w - 4, 40);
  vertex(36, 40);
  vertex(32, 44);
  vertex(20, 44);
  vertex(16, 40);
  vertex(4, 40);
  quadraticVertex(0, 40, 0, 36);
  endShape(CLOSE);
}

/** "if ... then" C block: top bar (52), mouth for the inner block (40), bottom bar (26). */
void ifPath(float w) {
  beginShape();
  vertex(0, 4);
  quadraticVertex(0, 0, 4, 0);
  vertex(16, 0);
  vertex(20, 4);
  vertex(32, 4);
  vertex(36, 0);
  vertex(w - 4, 0);
  quadraticVertex(w, 0, w, 4);
  vertex(w, 48);
  quadraticVertex(w, 52, w - 4, 52);
  vertex(52, 52);
  vertex(48, 56);
  vertex(36, 56);
  vertex(32, 52);
  vertex(20, 52);
  quadraticVertex(16, 52, 16, 56);
  vertex(16, 88);
  quadraticVertex(16, 92, 20, 92);
  vertex(w, 92);
  vertex(w, 114);
  quadraticVertex(w, 118, w - 4, 118);
  vertex(36, 118);
  vertex(32, 122);
  vertex(20, 122);
  vertex(16, 118);
  vertex(4, 118);
  quadraticVertex(0, 118, 0, 114);
  endShape(CLOSE);
}

/** The condition: a hexagonal "boolean" slot in the if block's top bar. */
void hexPath(float end) {
  beginShape();
  vertex(52, 10);
  vertex(end, 10);
  vertex(end + 16, 26);
  vertex(end, 42);
  vertex(52, 42);
  vertex(36, 26);
  endShape(CLOSE);
}
