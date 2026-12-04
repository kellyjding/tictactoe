// Game board: X comes from the pieces on the real board, O is Max's move.

void drawBoard() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("You are X, Max is O", BOARD_X, BOARD_Y - 8);
  drawButton(RESET_X, RESET_Y, RESET_W, "Reset board", overReset());
  drawSoundButton();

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
      // where Max would answer if you locked in now
      fill(200, 60, 40, 75);
      textSize(64);
      textAlign(CENTER, CENTER);
      text(ROBOT, x + CELL / 2, y + CELL / 2 - 6);
      fill(200, 60, 40, 150);
      textSize(11);
      textAlign(CENTER, BOTTOM);
      text("Max's plan", x + CELL / 2, y + CELL - 5);
    }
  }
  int[] line = game.winningLine();
  if (line != null) {
    stroke(30, 150, 60);
    strokeWeight(6);
    line(cellCX(line[0]), cellCY(line[0]), cellCX(line[2]), cellCY(line[2]));
  }

  drawLockButton();

  drawMax(LOCK_Y + LOCK_H + 18);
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
