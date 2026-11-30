// Tangible Tic-Tac-Toe: feasibility test for fiducial-marker block programs.
// You play X by clicking the board; the robot plays O using the block program
// read from the camera (reacTIVision over TUIO), or from simulated blocks when
// "source" is "simulated" in data/settings.json.
//
// The game, bot, parser and block sources are plain Java (.java tabs) with no
// Processing code, so tests/ can run them. The .pde tabs are UI only.

import java.util.*;

// Layout (pixels)
final int CAM_X = 20, CAM_Y = 50, CAM_W = 560, CAM_H = 420;  // camera view, 4:3 like reacTIVision's 640x480
final float CARD_W = 0.31, CARD_H = 0.11;                      // block size in the camera view, normalized
final int BOARD_X = 620, BOARD_Y = 50, CELL = 110;
final int PROG_X = 990, PROG_Y = 50, PROG_W = 390;
final int RESET_W = 110, RESET_H = 28, RESET_X = BOARD_X + 3 * CELL - RESET_W, RESET_Y = BOARD_Y - 36;

final char HUMAN = 'X', ROBOT = 'O';
final int ROBOT_DELAY_MS = 700;  // pause before the robot moves, so you can see it happen

BlockCatalog catalog;
ParserConfig cfg;
ProgramParser parser;
SimulatedBlockSource sim;
BlockSource source;
ParseResult result;

Game game = new Game();
long botSeed = 1;
float fieldWidthMm = 400;
int tuioPort = 3333;
boolean startWithTuio = true;
CameraTransform cameraTransform = new CameraTransform();
List<Marker> markers = new ArrayList<Marker>();

BotTrace proposal;          // what the robot would do now, with the committed program
String proposalKey = "";
BotTrace lastRobotMove;     // why the robot made its last move
String lastRobotProgram = "";
int lastBotSquare = -1;
int robotDueAt = -1;

PFont uiFont, blockFont;
ArrayList<String> configErrors = new ArrayList<String>();
String flashText = "";
int flashUntil = 0;
boolean handCover = false;

void setup() {
  size(1400, 800);
  pixelDensity(displayDensity());
  uiFont = createFont("SansSerif", 13);
  blockFont = createFont(pickFont(new String[] {"HelveticaNeue-Bold", "Helvetica-Bold", "Arial-BoldMT", "Arial Bold"}), 12);
  textFont(uiFont);
  loadConfig();
  parser = new ProgramParser(catalog, cfg);
  sim = new SimulatedBlockSource();
  setupSimCards();
  setupTuio(tuioPort, cameraTransform);
  source = startWithTuio ? tuio : sim;
}

void draw() {
  background(246);
  long now = millis();
  sim.setOccludeAll(handCover);
  markers = source.snapshot(now);
  result = parser.update(markers, now);
  updateProposal();
  runRobot();

  drawCameraPanel();
  drawBoard();
  drawProgramPanel();
  drawStatusBar();
}

/** Recompute the robot's move only when the program or board changes. */
void updateProposal() {
  String key = result.committed.key() + "|" + game;
  if (key.equals(proposalKey)) return;
  proposalKey = key;
  // Seeded from the board so the same board + program always gives the same "random" move.
  proposal = Bot.decide(result.committed, game, ROBOT, new Random(botSeed * 1000003L + game.toString().hashCode()));
}

boolean robotsTurn() {
  return !game.isOver() && game.turnByCount() == ROBOT;
}

/** After you place an X, the robot plays once its program gives it a move. */
void runRobot() {
  if (!robotsTurn()) {
    robotDueAt = -1;
    return;
  }
  if (robotDueAt < 0) robotDueAt = millis() + ROBOT_DELAY_MS;
  if (millis() < robotDueAt || !proposal.moved()) return;  // no move: wait until the program allows one
  game.set(proposal.square, ROBOT);
  lastBotSquare = proposal.square;
  lastRobotMove = proposal;
  lastRobotProgram = result.committed.key();
  robotDueAt = -1;
}

/** The trace to show: the pending decision on the robot's turn, otherwise its last move. */
BotTrace shownTrace() {
  return robotsTurn() ? proposal : lastRobotMove;
}

/** Index of the program block to highlight as the one that fired, or -1. */
int firedIndex() {
  if (robotsTurn()) return proposal.firedIndex;
  if (lastRobotMove != null && lastRobotProgram.equals(result.committed.key())) return lastRobotMove.firedIndex;
  return -1;
}

void resetGame() {
  game.reset();
  lastBotSquare = -1;
  lastRobotMove = null;
  robotDueAt = -1;
}

/** First of the candidate font names installed on this machine (falls back to SansSerif). */
String pickFont(String[] candidates) {
  List<String> installed = Arrays.asList(PFont.list());
  for (String f : candidates) if (installed.contains(f)) return f;
  return "SansSerif";
}

void flash(String s) {
  flashText = s;
  flashUntil = millis() + 3000;
}

// ---------------------------------------------------------------- config

void loadConfig() {
  catalog = new BlockCatalog();
  cfg = new ParserConfig();
  try {
    JSONObject types = loadJSONObject("blocks.json").getJSONObject("types");
    for (Object k : types.keys()) {
      String name = (String) k;
      BlockType t = BlockCatalog.parseType(name);
      if (t == null || t == BlockType.UNKNOWN) {
        configErrors.add("blocks.json: no block type called '" + name + "'");
        continue;
      }
      JSONObject o = types.getJSONObject(name);
      if (o.hasKey("label")) catalog.setLabel(t, o.getString("label"));
      JSONArray ids = o.getJSONArray("ids");
      for (int i = 0; i < ids.size(); i++) catalog.assign(ids.getInt(i), t);
    }
  } catch (Exception e) {
    configErrors.add("could not read data/blocks.json (" + e + "); using default IDs");
    catalog = BlockCatalog.defaults();
  }
  for (String err : catalog.errors()) configErrors.add("blocks.json: " + err);

  try {
    JSONObject s = loadJSONObject("settings.json");
    if (s.hasKey("programArea")) {
      JSONObject a = s.getJSONObject("programArea");
      cfg.areaX0 = a.getFloat("x0", cfg.areaX0);
      cfg.areaY0 = a.getFloat("y0", cfg.areaY0);
      cfg.areaX1 = a.getFloat("x1", cfg.areaX1);
      cfg.areaY1 = a.getFloat("y1", cfg.areaY1);
    }
    cfg.horizontal = s.getString("orderAxis", "vertical").equalsIgnoreCase("horizontal");
    cfg.flip = s.getBoolean("flip", cfg.flip);
    cfg.crossTolerance = s.getFloat("crossTolerance", cfg.crossTolerance);
    cfg.maxGap = s.getFloat("maxGap", cfg.maxGap);
    cfg.joinMs = s.getInt("joinMs", (int) cfg.joinMs);
    cfg.leaveMs = s.getInt("leaveMs", (int) cfg.leaveMs);
    cfg.stableMs = s.getInt("stableMs", (int) cfg.stableMs);
    botSeed = s.getInt("randomSeed", 1);
    fieldWidthMm = s.getFloat("fieldWidthMm", fieldWidthMm);
    tuioPort = s.getInt("tuioPort", tuioPort);
    startWithTuio = !s.getString("source", "tuio").equalsIgnoreCase("simulated");
    cameraTransform.mirrorX = s.getBoolean("mirrorX", false);
    cameraTransform.mirrorY = s.getBoolean("mirrorY", false);
  } catch (Exception e) {
    configErrors.add("could not read data/settings.json (" + e + "); using defaults");
  }
}

// ---------------------------------------------------------------- input

void keyPressed() {
  // Simulated blocks only: H covers every marker while held (a hand over the blocks),
  // C puts every block back in the tray.
  char k = Character.toLowerCase(key);
  if (k == 'h') handCover = true;
  else if (k == 'c') sim.sendAllHome();
}

void keyReleased() {
  if (Character.toLowerCase(key) == 'h') handCover = false;
}

SimulatedBlockSource.Card dragging = null;
float dragDX, dragDY;

float toNormX(float px) { return (px - CAM_X) / (float) CAM_W; }
float toNormY(float py) { return (py - CAM_Y) / (float) CAM_H; }

boolean overReset() {
  return mouseX >= RESET_X && mouseX < RESET_X + RESET_W && mouseY >= RESET_Y && mouseY < RESET_Y + RESET_H;
}

void mousePressed() {
  if (overReset()) {
    resetGame();
    return;
  }
  int sq = boardSquareAt(mouseX, mouseY);
  if (sq > 0) {
    if (game.isOver()) flash("Game over - press Reset board to play again");
    else if (robotsTurn()) flash("Wait for the robot's move");
    else if (!game.isFree(sq)) flash("That square is taken");
    else game.set(sq, HUMAN);
    return;
  }
  if (source != sim) return;
  float nx = toNormX(mouseX), ny = toNormY(mouseY);
  SimulatedBlockSource.Card c = sim.cardAt(nx, ny, CARD_W / 2, CARD_H / 2);
  if (c == null) return;
  if (mouseButton == RIGHT) {
    if (c.inView()) c.hidden = !c.hidden;
    return;
  }
  sim.bringToFront(c);
  dragging = c;
  dragDX = c.x - nx;
  dragDY = c.y - ny;
}

void mouseDragged() {
  if (dragging != null) sim.moveCard(dragging, toNormX(mouseX) + dragDX, toNormY(mouseY) + dragDY);
}

void mouseReleased() {
  if (dragging == null) return;
  if (!dragging.inView()) sim.sendHome(dragging);  // dropped outside the camera: back to the tray
  dragging = null;
}

int boardSquareAt(int mx, int my) {
  if (mx < BOARD_X || my < BOARD_Y || mx >= BOARD_X + 3 * CELL || my >= BOARD_Y + 3 * CELL) return -1;
  int col = (mx - BOARD_X) / CELL, row = (my - BOARD_Y) / CELL;
  return row * 3 + col + 1;
}
