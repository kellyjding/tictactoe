// Real camera input: reacTIVision sends TUIO 1.1 over UDP; the TUIO library receives it.
// This is the only tab that uses the TUIO library.

import TUIO.*;

TuioProcessing tuioClient;
TuioBlockSource tuio;

// Written on the TUIO thread, read on the draw thread.
volatile int tuioFrames = 0;
volatile int lastTuioFrameMs = -1;

class TuioBlockSource implements BlockSource {
  final int port;
  final CameraTransform transform;
  int framesAtLastCheck = 0, lastCheckMs = 0;
  float fps = 0;

  TuioBlockSource(int port, CameraTransform transform) {
    this.port = port;
    this.transform = transform;
  }

  List<Marker> snapshot(long now) {
    ArrayList<Marker> out = new ArrayList<Marker>();
    ArrayList<TuioObject> objs = tuioClient.getTuioObjectList();  // a copy, safe to iterate
    for (TuioObject o : objs) {
      out.add(transform.apply(new Marker(o.getSymbolID(), o.getSessionID(), o.getX(), o.getY(), o.getAngle(), now)));
    }
    return out;
  }

  String name() {
    return "reacTIVision, UDP " + port;
  }

  /** TUIO frames per second, measured over about the last second. */
  void updateRate() {
    int t = millis();
    if (t - lastCheckMs >= 1000) {
      fps = (tuioFrames - framesAtLastCheck) * 1000f / (t - lastCheckMs);
      framesAtLastCheck = tuioFrames;
      lastCheckMs = t;
    }
  }

  /** null if data is arriving, otherwise a hint for the status line. */
  String problem() {
    if (lastTuioFrameMs < 0) return "no messages from reacTIVision yet - is it running and sending to port " + port + "?";
    int quiet = millis() - lastTuioFrameMs;
    if (quiet > 3000) return "no messages from reacTIVision for " + (quiet / 1000) + " s";
    return null;
  }
}

void setupTuio(int port, CameraTransform transform) {
  tuioClient = new TuioProcessing(this, port);
  tuio = new TuioBlockSource(port, transform);
}

// --- TUIO callbacks (called on the TUIO thread). Positions are read by polling in
// TuioBlockSource.snapshot(), so only refresh() does anything; the empty ones stop
// the library from printing "missing method" warnings.

void refresh(TuioTime frameTime) {
  tuioFrames++;
  lastTuioFrameMs = millis();
}
void addTuioObject(TuioObject o) {}
void updateTuioObject(TuioObject o) {}
void removeTuioObject(TuioObject o) {}
void addTuioCursor(TuioCursor c) {}
void updateTuioCursor(TuioCursor c) {}
void removeTuioCursor(TuioCursor c) {}
void addTuioBlob(TuioBlob b) {}
void updateTuioBlob(TuioBlob b) {}
void removeTuioBlob(TuioBlob b) {}

// --- drawing real markers in the camera view

void drawTuioMarkers(List<Marker> markers) {
  for (Marker m : markers) {
    drawBlockAt(m.x, m.y, m.id, cfg.inArea(m.x, m.y) ? 255 : 80, "");
  }
}

void drawTuioHelp(List<Marker> markers) {
  float y = CAM_Y + CAM_H + 24;
  tuio.updateRate();
  String problem = tuio.problem();
  textAlign(LEFT, TOP);
  textSize(13);
  if (problem != null) {
    fill(190, 40, 30);
    text(problem, CAM_X, y, CAM_W, 40);
  } else {
    fill(30, 120, 50);
    text("receiving from reacTIVision: " + nf(tuio.fps, 0, 1) + " frames/s, " + markers.size() + " markers visible", CAM_X, y);
  }
  y += 44;
  fill(70);
  textSize(12);
  textLeading(17);
  text("Place blocks in the blue program area, one below the other under the hat.\n"
     + "Faded blocks are outside the program area and are ignored.\n"
     + "Dots: green = in program, orange = appearing, grey = missing.\n"
     + "Mirroring and program area: data/settings.json (mirrorX, mirrorY, programArea).",
       CAM_X, y, CAM_W, 120);
}
