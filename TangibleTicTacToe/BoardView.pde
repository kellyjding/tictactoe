// Game board: X comes from the pieces on the real board, O is the robot's move.

void drawBoard() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("Game - you are X", BOARD_X, BOARD_Y - 8);
  drawButton(RESET_X, RESET_Y, RESET_W, "Reset board", overReset());

  List<Integer> conflicts = match.conflicts();
  for (int sq = 1; sq <= 9; sq++) {
    int x = BOARD_X + ((sq - 1) % 3) * CELL, y = BOARD_Y + ((sq - 1) / 3) * CELL;
    stroke(90);
    strokeWeight(1);
    if (conflicts.contains(sq)) fill(255, 205, 195);
    else if (sq == lastBotSquare) fill(255, 238, 160);
    else fill(255);
    rect(x, y, CELL, CELL);
    fill(170);
    textSize(11);
    textAlign(LEFT, TOP);
    text(sq, x + 5, y + 4);
    char c = game.get(sq);
    boolean pendingX = boardReading.candidate.contains(sq) && !boardReading.committed.contains(sq) && c == Game.EMPTY;
    if (c != Game.EMPTY || pendingX) {
      char shown = pendingX ? HUMAN : c;
      fill(shown == HUMAN ? color(40, 80, 200, pendingX ? 70 : 255) : color(200, 60, 40));
      textSize(64);
      textAlign(CENTER, CENTER);
      text(shown, x + CELL / 2, y + CELL / 2 - 6);
    } else if (sq == previewSquare()) {
      // where the robot would answer if you locked in now
      fill(200, 60, 40, 75);
      textSize(64);
      textAlign(CENTER, CENTER);
      text(ROBOT, x + CELL / 2, y + CELL / 2 - 6);
      fill(200, 60, 40, 150);
      textSize(11);
      textAlign(CENTER, BOTTOM);
      text("robot's plan", x + CELL / 2, y + CELL - 5);
    }
  }
  int[] line = game.winningLine();
  if (line != null) {
    stroke(30, 150, 60);
    strokeWeight(6);
    line(cellCX(line[0]), cellCY(line[0]), cellCX(line[2]), cellCY(line[2]));
  }

  drawLockButton();

  // Whose turn, what's wrong, and why the robot did what it did
  float y = LOCK_Y + LOCK_H + 14;
  float w = PROG_X - BOARD_X - 30;
  Match.State st = match.state();
  String headline;
  color hc;
  if (st == Match.State.ROBOT_TURN) {
    headline = proposal.moved()
      ? "The robot would play square " + proposal.square + ". Move your X to try other squares, then press Lock in move."
      : "The robot can't move yet";
    hc = proposal.moved() ? color(20) : color(180, 60, 40);
  } else {
    headline = match.message();
    boolean bad = st == Match.State.TOO_MANY_X || st == Match.State.X_MISSING || st == Match.State.CONFLICT;
    hc = bad ? color(180, 60, 40) : color(20);
  }
  fill(hc);
  textAlign(LEFT, TOP);
  textSize(15);
  textLeading(19);
  text(headline, BOARD_X, y, w, 42);
  y += 44;

  textSize(12);
  if (!boardReading.stable) {
    fill(150, 100, 0);
    text("Reading the board...", BOARD_X, y);
    y += 18;
  }
  for (String p : boardReading.problems) {
    fill(180, 60, 40);
    text(p, BOARD_X, y);
    y += 18;
  }

  BotTrace t = shownTrace();
  if (t == null) return;
  y += 4;
  fill(110);
  text(st == Match.State.ROBOT_TURN ? "Robot's plan:" : "Robot's last move:", BOARD_X, y);
  y += 18;
  fill(40);
  textSize(13);
  textLeading(17);
  text(t.summary, BOARD_X, y, w, 40);
  y += 42;
  fill(110);
  textSize(11);
  textLeading(15);
  for (String s : t.steps) {
    if (y > height - 70) break;
    text(s, BOARD_X, y, w, 32);
    y += 28;
  }
}

float cellCX(int sq) { return BOARD_X + ((sq - 1) % 3) * CELL + CELL / 2; }
float cellCY(int sq) { return BOARD_Y + ((sq - 1) / 3) * CELL + CELL / 2; }

/** Big button under the board: green when your move can be locked in, grey (with the reason) when not. */
void drawLockButton() {
  String why = lockBlocker();
  boolean on = why == null;
  boolean hover = on && overLock();
  strokeWeight(1);
  stroke(on ? color(30, 120, 55) : color(185));
  fill(on ? (hover ? color(45, 150, 70) : color(55, 165, 80)) : color(232));
  rect(LOCK_X, LOCK_Y, LOCK_W, LOCK_H, 8);
  fill(on ? color(255) : color(140));
  textAlign(CENTER, CENTER);
  textSize(15);
  text(on ? "Lock in move" : "Lock in move  (" + why + ")", LOCK_X + LOCK_W / 2, LOCK_Y + LOCK_H / 2 - 1);
}
