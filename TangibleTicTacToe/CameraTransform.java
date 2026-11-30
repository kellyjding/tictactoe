/**
 * Corrects for how the camera is mounted, before markers reach the parser.
 * mirrorX: the image is flipped left-right (e.g. a front camera looking at you).
 * mirrorY: the image is flipped top-bottom.
 * (Rotations of 90 degrees are handled by ParserConfig.horizontal + flip.)
 */
public class CameraTransform {
  public boolean mirrorX = false;
  public boolean mirrorY = false;

  public Marker apply(Marker m) {
    if (!mirrorX && !mirrorY) return m;
    float x = mirrorX ? 1f - m.x : m.x;
    float y = mirrorY ? 1f - m.y : m.y;
    double a = m.angle;
    if (mirrorX) a = Math.PI - a;
    if (mirrorY) a = -a;
    double twoPi = 2 * Math.PI;
    a = ((a % twoPi) + twoPi) % twoPi;
    return new Marker(m.id, m.sessionId, x, y, (float) a, m.timeMs);
  }
}
