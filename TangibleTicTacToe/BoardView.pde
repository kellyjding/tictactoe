// Board: you click empty squares to place X; the robot answers with O.

void drawBoard() {
  fill(30);
  textAlign(LEFT, BOTTOM);
  textSize(15);
  text("Board - you are X", BOARD_X, BOARD_Y - 8);
  drawResetButton();

  int hover = (!game.isOver() && !robotsTurn()) ? boardSquareAt(mouseX, mouseY) : -1;
  for (int sq = 1; sq <= 9; sq++) {
    int x = BOARD_X + ((sq - 1) % 3) * CELL, y = BOARD_Y + ((sq - 1) / 3) * CELL;
    stroke(90);
    strokeWeight(1);
    fill(sq == lastBotSquare ? color(255, 238, 160) : color(255));
    rect(x, y, CELL, CELL);
    fill(170);
    textSize(11);
    textAlign(LEFT, TOP);
    text(sq, x + 5, y + 4);
    char c = game.get(sq);
    if (c != Game.EMPTY || (sq == hover && game.isFree(sq))) {
      boolean preview = c == Game.EMPTY;
      char shown = preview ? HUMAN : c;
      fill(shown == 'X' ? color(40, 80, 200, preview ? 50 : 255) : color(200, 60, 40));
      textSize(64);
      textAlign(CENTER, CENTER);
      text(shown, x + CELL / 2, y + CELL / 2 - 6);
    }
  }
  int[] line = game.winningLine();
  if (line != null) {
    stroke(30, 150, 60);
    strokeWeight(6);
    line(cellCX(line[0]), cellCY(line[0]), cellCX(line[2]), cellCY(line[2]));
  }

  // Whose turn, and why the robot did what it did
  float y = BOARD_Y + 3 * CELL + 22;
  float w = PROG_X - BOARD_X - 30;
  textAlign(LEFT, TOP);
  textSize(16);
  char winner = game.winner();
  if (winner == HUMAN) { fill(30, 120, 50); text("You win!", BOARD_X, y); }
  else if (winner == ROBOT) { fill(180, 60, 40); text("The robot wins.", BOARD_X, y); }
  else if (game.isFull()) { fill(60); text("Draw.", BOARD_X, y); }
  else if (robotsTurn() && proposal.moved()) { fill(60); text("Robot is thinking...", BOARD_X, y); }
  else if (robotsTurn()) { fill(180, 60, 40); text("The robot can't move yet", BOARD_X, y); }
  else { fill(20); text("Your turn: click a square to place an X.", BOARD_X, y); }
  y += 30;

  BotTrace t = shownTrace();
  if (t == null || game.isOver() && !robotsTurn() && t != lastRobotMove) return;
  textSize(12);
  fill(110);
  text(robotsTurn() ? "Robot:" : "Robot's last move:", BOARD_X, y);
  y += 18;
  fill(40);
  textSize(13);
  textLeading(17);
  text(t.summary, BOARD_X, y, w, 40);
  y += 44;
  fill(110);
  textSize(11);
  textLeading(15);
  for (String s : t.steps) {
    text(s, BOARD_X, y, w, 32);
    y += 30;
    if (y > height - 60) break;
  }
}

void drawResetButton() {
  boolean over = overReset();
  stroke(over ? color(60, 110, 200) : color(150));
  strokeWeight(1);
  fill(over ? color(232, 240, 255) : color(255));
  rect(RESET_X, RESET_Y, RESET_W, RESET_H, 6);
  fill(over ? color(40, 80, 170) : color(50));
  textAlign(CENTER, CENTER);
  textSize(13);
  text("Reset board", RESET_X + RESET_W / 2, RESET_Y + RESET_H / 2 - 1);
}

float cellCX(int sq) { return BOARD_X + ((sq - 1) % 3) * CELL + CELL / 2; }
float cellCY(int sq) { return BOARD_Y + ((sq - 1) / 3) * CELL + CELL / 2; }
