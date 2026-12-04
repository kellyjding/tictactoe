// Max: the robot character under the game board. It says what it is about to do (or just
// did) and why, in plain words, and shows the questions its rules asked in order.
// The words come from MaxSays.java; this tab only draws.

final int HAPPY = 0, THINKING = 1, WORRIED = 2, SAD = 3;
final color MAX_BODY = #D5DEEB, MAX_LINE = #46556E, MAX_RED = #C83C28;

void drawMax(float top) {
  int mood = HAPPY;
  String say;
  Match.State st = match.state();
  if (!boardReading.problems.isEmpty()) {
    mood = WORRIED;
    say = "Hmm, I see " + boardReading.problems.get(0) + ". Take one off.";
  } else if (st == Match.State.TOO_MANY_X || st == Match.State.X_MISSING || st == Match.State.CONFLICT) {
    mood = WORRIED;
    say = match.message();
  } else if (st == Match.State.OVER) {
    char w = game.winner();
    if (w == ROBOT) say = "I win! Can you change my rules so I win faster?";
    else if (w == HUMAN) { mood = SAD; say = "You beat me! Can you teach me better rules?"; }
    else say = "It's a draw! Nobody wins.";
    say += " Clear the board and press Reset board to play again.";
  } else if (st == Match.State.ROBOT_TURN) {
    if (!result.committed.hasHat || !proposal.moved()) mood = THINKING;
    say = MaxSays.plan(proposal);
  } else if (lastRobotMove != null) {
    say = MaxSays.played(lastRobotMove) + " Your turn!";
  } else {
    say = "Hi, I'm Max! I play O. Put an X on the board to start.";
  }

  maxHears(say);

  // Max on the left, speech bubble to its right
  float cx = BOARD_X + 36;
  drawMaxFigure(cx, top + 4, mood);
  float bx = BOARD_X + 92, bw = PROG_X - 30 - bx;
  textSize(15);
  ArrayList<String> lines = wrapLines(say, bw - 24);
  float bh = max(56, lines.size() * 20 + 20);
  stroke(MAX_LINE);
  strokeWeight(1.5);
  fill(255);
  rect(bx, top, bw, bh, 12);
  // tail pointing at Max's head
  noStroke();
  triangle(bx + 1, top + 22, bx + 1, top + 38, bx - 13, top + 26);
  stroke(MAX_LINE);
  line(bx, top + 38, bx - 13, top + 26);
  line(bx - 13, top + 26, bx, top + 22);
  fill(mood == WORRIED ? color(170, 55, 35) : color(25));
  textAlign(LEFT, TOP);
  for (int i = 0; i < lines.size(); i++) text(lines.get(i), bx + 12, top + 10 + i * 20);

  drawMaxChecklist(top + max(bh, 112) + 16);
}

/** "How I decided": each rule's question in order, with yes/no. */
void drawMaxChecklist(float y) {
  BotTrace t = shownTrace();
  if (t == null || t.checked.isEmpty()) return;
  fill(110);
  textSize(13);
  textAlign(LEFT, TOP);
  text("How I decided:", BOARD_X, y);
  y += 22;
  for (int i = 0; i < t.checked.size(); i++) {
    if (y > height - 75) break;
    BlockType bt = t.checked.get(i);
    boolean yes = t.moved() && i == t.checked.size() - 1;
    float my = y + 9;
    noStroke();
    fill(yes ? color(55, 165, 80) : color(205));
    ellipse(BOARD_X + 9, my, 18, 18);
    stroke(255);
    strokeWeight(2.5);
    if (yes) {
      line(BOARD_X + 4.5, my, BOARD_X + 8, my + 3.5);
      line(BOARD_X + 8, my + 3.5, BOARD_X + 14, my - 3.5);
    } else {
      line(BOARD_X + 5.5, my - 3.5, BOARD_X + 12.5, my + 3.5);
      line(BOARD_X + 12.5, my - 3.5, BOARD_X + 5.5, my + 3.5);
    }
    noStroke();
    fill(typeColor(bt));
    rect(BOARD_X + 24, y + 1, 6, 16, 2);
    fill(yes ? color(25) : color(120));
    textSize(14);
    textAlign(LEFT, CENTER);
    String q = MaxSays.question(bt);
    if (bt != BlockType.RANDOM) q += yes ? "  Yes!" : "  No";
    if (yes) q += "  → square " + t.square;
    text(q, BOARD_X + 38, my - 1);
    y += 26;
  }
}

void drawMaxFigure(float cx, float top, int mood) {
  strokeWeight(2);
  stroke(MAX_LINE);
  // antenna
  line(cx, top + 14, cx, top + 2);
  fill(MAX_RED);
  ellipse(cx, top + 2, 9, 9);
  // arms (one waves when happy)
  stroke(MAX_LINE);
  strokeWeight(5);
  line(cx - 26, top + 72, cx - 36, top + 92);
  if (mood == HAPPY) line(cx + 26, top + 72, cx + 38, top + 56);
  else line(cx + 26, top + 72, cx + 36, top + 92);
  strokeWeight(2);
  // body with an O on the chest
  fill(MAX_BODY);
  rect(cx - 26, top + 62, 52, 42, 8);
  noFill();
  stroke(MAX_RED);
  strokeWeight(3);
  ellipse(cx, top + 83, 18, 18);
  // legs
  stroke(MAX_LINE);
  strokeWeight(5);
  line(cx - 12, top + 104, cx - 12, top + 114);
  line(cx + 12, top + 104, cx + 12, top + 114);
  // head and face screen
  strokeWeight(2);
  fill(MAX_BODY);
  rect(cx - 32, top + 14, 64, 46, 12);
  noStroke();
  fill(40, 50, 70);
  rect(cx - 24, top + 21, 48, 32, 8);
  // eyes
  fill(120, 220, 255);
  float ey = top + 32 + (mood == THINKING ? -3 : 0);
  float ex = mood == THINKING ? 3 : 0;
  if (mood == SAD) {
    stroke(120, 220, 255);
    strokeWeight(2);
    noFill();
    arc(cx - 10, ey + 2, 9, 7, PI, TWO_PI);
    arc(cx + 10, ey + 2, 9, 7, PI, TWO_PI);
  } else {
    ellipse(cx - 10 + ex, ey, 8, 8);
    ellipse(cx + 10 + ex, ey, 8, 8);
  }
  // mouth
  stroke(120, 220, 255);
  strokeWeight(2);
  noFill();
  float my = top + 44;
  if (mood == HAPPY) arc(cx, my - 2, 16, 9, 0, PI);
  else if (mood == THINKING) line(cx - 4, my, cx + 6, my - 1);
  else arc(cx, my + 3, 14, 8, PI, TWO_PI);
}

/** Split text into lines no wider than w at the current text size. */
ArrayList<String> wrapLines(String s, float w) {
  ArrayList<String> out = new ArrayList<String>();
  String line = "";
  for (String word : s.split(" ")) {
    String tryLine = line.isEmpty() ? word : line + " " + word;
    if (textWidth(tryLine) <= w || line.isEmpty()) line = tryLine;
    else {
      out.add(line);
      line = word;
    }
  }
  if (!line.isEmpty()) out.add(line);
  return out;
}
