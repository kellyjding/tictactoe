/**
 * Where the physical 3x3 grid is in the camera picture (normalized coordinates).
 * (x0, y0) is the outer corner at square 1, (x1, y1) the outer corner at square 9.
 * x1 may be smaller than x0 (or y1 than y0) if the board appears mirrored.
 */
public class BoardArea {
  public float x0 = 0.05f, y0 = 0.15f, x1 = 0.45f, y1 = 0.86f;

  /** Square 1-9 under the point, or -1 if it is off the grid. */
  public int squareAt(float x, float y) {
    if (x < Math.min(x0, x1) || x > Math.max(x0, x1) || y < Math.min(y0, y1) || y > Math.max(y0, y1)) return -1;
    int col = clamp((int) ((x - x0) / (x1 - x0) * 3));
    int row = clamp((int) ((y - y0) / (y1 - y0) * 3));
    return row * 3 + col + 1;
  }

  private static int clamp(int i) {
    return Math.max(0, Math.min(2, i));
  }

  public float cellCenterX(int sq) {
    return x0 + (x1 - x0) * (((sq - 1) % 3) + 0.5f) / 3f;
  }

  public float cellCenterY(int sq) {
    return y0 + (y1 - y0) * (((sq - 1) / 3) + 0.5f) / 3f;
  }

  /** Fit the grid from pieces placed in the middle of square 1 (a) and square 9 (b). */
  public void calibrate(float ax, float ay, float bx, float by) {
    float cw = (bx - ax) / 2f, ch = (by - ay) / 2f;  // one cell, center to center
    x0 = ax - cw / 2f;
    y0 = ay - ch / 2f;
    x1 = bx + cw / 2f;
    y1 = by + ch / 2f;
  }
}
