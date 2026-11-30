/**
 * One detected fiducial marker, in normalized camera coordinates
 * (0..1, origin top-left, the same convention TUIO 1.1 uses).
 * Pure Java: no Processing classes, so it can be unit-tested.
 */
public class Marker {
  public final int id;          // fiducial (symbol) ID
  public final long sessionId;  // TUIO session ID: new each time the camera re-acquires a marker
  public final float x, y;      // normalized 0..1
  public final float angle;     // radians
  public final long timeMs;

  public Marker(int id, long sessionId, float x, float y, float angle, long timeMs) {
    this.id = id;
    this.sessionId = sessionId;
    this.x = x;
    this.y = y;
    this.angle = angle;
    this.timeMs = timeMs;
  }

  @Override
  public String toString() {
    return String.format("Marker(id=%d, x=%.3f, y=%.3f, a=%.2f)", id, x, y, angle);
  }
}
