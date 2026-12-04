// Tangible Tic-Tac-Toe: feasibility test for fiducial-marker block programs.
// The camera sees two things: X pieces on a physical 3x3 board (left), and a stack of
// program blocks (right). You play X with the pieces; the robot plays O on screen,
// following the block program. reacTIVision sends the markers over TUIO; set
// "source": "simulated" in data/settings.json to use draggable on-screen pieces instead.
//
// The game, bot, parser and readers are plain Java (.java tabs) with no Processing code,
// so tests/ can run them. The .pde tabs are UI only.

import java.util.*;

// Layout (pixels)
final int CAM_X = 20, CAM_Y = 50, CAM_W = 560;
int CAM_H = 315;                                // from cameraWidth/cameraHeight in settings.json
final int PIECE_PX = 34;                        // an X piece drawn in the camera view
final int BOARD_X = 620, BOARD_Y = 50, CELL = 110;
final int PROG_X = 990, PROG_Y = 50, PROG_W = 390;
final int BTN_H = 28;
final int RESET_W = 110, RESET_X = BOARD_X + 3 * CELL - RESET_W, RESET_Y = BOARD_Y - 36;
final int CALIB_W = 140, CALIB_X = CAM_X + CAM_W - CALIB_W, CALIB_Y = CAM_Y - 36;

// Lock in move: under the game board. The robot only plays when you press it.
final int LOCK_X = BOARD_X, LOCK_Y = BOARD_Y + 3 * CELL + 12, LOCK_W = 3 * CELL, LOCK_H = 40;

final char HUMAN = Match.HUMAN, ROBOT = Match.ROBOT;

BlockCatalog catalog;
ParserConfig cfg;
ProgramParser parser;
BoardArea boardArea = new BoardArea();
BoardReader boardReader;
SimulatedBlockSource sim;
BlockSource source;
ParseResult result;
BoardReading boardReading;
Match match = new Match();
Game game = new Game();

long botSeed = 1;
float fieldWidthMm = 400;
float cameraWidth = 1280, cameraHeight = 720;
int tuioPort = 3333;
boolean startWithTuio = true;
CameraTransform cameraTransform = new CameraTransform();
List<Marker> markers = new ArrayList<Marker>();

BotTrace proposal;          // what the robot would do now, with the committed program
String proposalKey = "";
BotTrace lastRobotMove;     // why the robot made its last move
String lastRobotProgram = "";
int lastBotSquare = -1;

PFont uiFont, blockFont;
ArrayList<String> configErrors = new ArrayList<String>();
String flashText = "";
int flashUntil = 0;
boolean handCover = false;

void setup() {
  size(1400, 800);
  pixelDensity(displayDensity());
  uiFont = createFont("SansSerif", 13);
  blockFont = createFont(pickFont(new String[] {"HelveticaNeue-Bold", "Helvetica-Bold", "Arial-BoldMT", "Arial Bold"}), 15);
  textFont(uiFont);
  loadConfig();
  CAM_H = round(CAM_W * cameraHeight / cameraWidth);
  parser = new ProgramParser(catalog, cfg);
  boardReader = new BoardReader(catalog, cfg, boardArea);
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
  boardReading = boardReader.update(markers, now);
  match.setXSquares(boardReading.committed);
  game = match.game();
  updateProposal();
  updateSounds();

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
  return match.state() == Match.State.ROBOT_TURN;
}

/** Why Lock in move can't be pressed right now, or null if it can. Until you press it you
 *  can move your X (or the blocks) around and watch where the robot would answer. */
String lockBlocker() {
  if (!robotsTurn()) return match.state() == Match.State.YOUR_TURN ? "Place an X first" : "Fix the board first";
  if (!boardReading.stable) return "Reading the board...";
  if (!result.stable) return "Reading the program...";
  if (!proposal.moved()) return "Max has no move";
  return null;
}

/** Lock in move: your X counts, and the robot plays the move it was showing. */
void lockInMove() {
  String why = lockBlocker();
  if (why != null) {
    flash("Can't lock in yet: " + why.toLowerCase());
    return;
  }
  match.robotPlays(proposal.square);
  game = match.game();
  lastBotSquare = proposal.square;
  lastRobotMove = proposal;
  lastRobotProgram = result.committed.key();
  playTones(SND_PLACE);
}

/** The square the robot would play if you locked in now, or -1. */
int previewSquare() {
  return robotsTurn() && proposal != null && proposal.moved() ? proposal.square : -1;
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
  match.reset();
  game = match.game();
  lastBotSquare = -1;
  lastRobotMove = null;
}

/** Fit the grid to two X pieces placed in the middle of squares 1 and 9, then save it. */
void calibrateBoard() {
  ArrayList<Marker> xs = new ArrayList<Marker>();
  for (Marker m : markers) if (catalog.isXPiece(m.id)) xs.add(m);
  if (xs.size() != 2) {
    flash("To calibrate, put one X piece in the middle of square 1 (top left) and one in square 9 (bottom right). The camera sees "
          + xs.size() + " X pieces.");
    return;
  }
  Marker a = xs.get(0), b = xs.get(1);
  if (a.x + a.y > b.x + b.y) { Marker t = a; a = b; b = t; }  // a = top-left in the picture = square 1
  if (abs(b.x - a.x) < 0.05 || abs(b.y - a.y) < 0.05) {
    flash("Those two X pieces are too close together. Put them on squares 1 and 9 (opposite corners).");
    return;
  }
  boardArea.calibrate(a.x, a.y, b.x, b.y);
  boardReader.clear();
  saveBoardCalibration();
  flash("Board calibrated and saved to data/board.json");
}

/** First of the candidate font names installed on this machine (falls back to SansSerif). */
String pickFont(String[] candidates) {
  List<String> installed = Arrays.asList(PFont.list());
  for (String f : candidates) if (installed.contains(f)) return f;
  return "SansSerif";
}

void flash(String s) {
  flashText = s;
  flashUntil = millis() + 5000;
}

// ---------------------------------------------------------------- config

void loadConfig() {
  catalog = new BlockCatalog();
  cfg = new ParserConfig();
  try {
    JSONObject bj = loadJSONObject("blocks.json");
    JSONObject types = bj.getJSONObject("types");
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
    if (bj.hasKey("xPieces")) {
      JSONArray ids = bj.getJSONObject("xPieces").getJSONArray("ids");
      for (int i = 0; i < ids.size(); i++) catalog.assignXPiece(ids.getInt(i));
    }
  } catch (Exception e) {
    configErrors.add("could not read data/blocks.json (" + e + "); using default IDs");
    catalog = BlockCatalog.defaults();
  }
  for (String err : catalog.errors()) configErrors.add("blocks.json: " + err);
  if (catalog.xPieceIds().isEmpty()) configErrors.add("blocks.json: no X piece IDs (\"xPieces\")");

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
    cameraWidth = s.getFloat("cameraWidth", cameraWidth);
    cameraHeight = s.getFloat("cameraHeight", cameraHeight);
    tuioPort = s.getInt("tuioPort", tuioPort);
    soundOn = s.getBoolean("sound", soundOn);
    maxVoice = s.getString("maxVoice", maxVoice);
    startWithTuio = !s.getString("source", "tuio").equalsIgnoreCase("simulated");
    cameraTransform.mirrorX = s.getBoolean("mirrorX", false);
    cameraTransform.mirrorY = s.getBoolean("mirrorY", false);
  } catch (Exception e) {
    configErrors.add("could not read data/settings.json (" + e + "); using defaults");
  }

  // Board grid position: written by the Calibrate board button. Defaults if never calibrated.
  File bf = new File(dataPath("board.json"));
  if (bf.exists()) {
    try {
      JSONObject b = loadJSONObject(bf.getAbsolutePath());
      boardArea.x0 = b.getFloat("x0", boardArea.x0);
      boardArea.y0 = b.getFloat("y0", boardArea.y0);
      boardArea.x1 = b.getFloat("x1", boardArea.x1);
      boardArea.y1 = b.getFloat("y1", boardArea.y1);
    } catch (Exception e) {
      configErrors.add("could not read data/board.json (" + e + "); press Calibrate board");
    }
  }
}

void saveBoardCalibration() {
  JSONObject b = new JSONObject();
  b.setString("_comment", "Written by the Calibrate board button: outer corners of the 3x3 grid (square 1 corner = x0,y0; square 9 corner = x1,y1), normalized camera coordinates.");
  b.setFloat("x0", boardArea.x0);
  b.setFloat("y0", boardArea.y0);
  b.setFloat("x1", boardArea.x1);
  b.setFloat("y1", boardArea.y1);
  saveJSONObject(b, dataPath("board.json"));
}

// ---------------------------------------------------------------- input

void keyPressed() {
  // Simulated input only: H covers every marker while held (a hand over the table),
  // C puts every block and piece back in the tray.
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

boolean over(int x, int y, int w, int h) {
  return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
}
boolean overReset() { return over(RESET_X, RESET_Y, RESET_W, BTN_H); }
boolean overCalibrate() { return over(CALIB_X, CALIB_Y, CALIB_W, BTN_H); }
boolean overLock() { return over(LOCK_X, LOCK_Y, LOCK_W, LOCK_H); }

void mousePressed() {
  if (overReset()) { resetGame(); return; }
  if (overSound()) { toggleSound(); return; }
  if (overCalibrate()) { calibrateBoard(); return; }
  if (overLock()) { lockInMove(); return; }
  if (source != sim) return;
  SimulatedBlockSource.Card c = simCardAt(mouseX, mouseY);
  if (c == null) return;
  if (mouseButton == RIGHT) {
    if (c.inView()) c.hidden = !c.hidden;
    return;
  }
  sim.bringToFront(c);
  dragging = c;
  dragDX = c.x - toNormX(mouseX);
  dragDY = c.y - toNormY(mouseY);
}

void mouseDragged() {
  if (dragging != null) sim.moveCard(dragging, toNormX(mouseX) + dragDX, toNormY(mouseY) + dragDY);
}

void mouseReleased() {
  if (dragging == null) return;
  if (!dragging.inView()) sim.sendHome(dragging);  // dropped outside the camera: back to the tray
  dragging = null;
}
