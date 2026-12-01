/** Geometry and timing for ProgramParser. Loaded from data/settings.json by the sketch. */
public class ParserConfig {
  /** Program area, in normalized camera coordinates. Markers outside it are ignored. */
  public float areaX0 = 0.5f, areaY0 = 0f, areaX1 = 1f, areaY1 = 1f;

  /** false: stack is read top-to-bottom along y. true: read left-to-right along x. */
  public boolean horizontal = false;
  /** Reverse the reading direction (camera mounted upside down or mirrored). */
  public boolean flip = false;

  /** Max sideways offset from the hat (normalized units) for a block to count as in the stack. */
  public float crossTolerance = 0.12f;
  /** Max center-to-center distance along the stack between consecutive blocks. 1 = no limit. */
  public float maxGap = 1f;

  /** A marker must be seen this long before it joins. */
  public long joinMs = 300;
  /** A marker must be missing this long before it leaves. */
  public long leaveMs = 300;
  /** The program must be unchanged this long before it commits. */
  public long stableMs = 500;

  public boolean inArea(float x, float y) {
    return x >= Math.min(areaX0, areaX1) && x <= Math.max(areaX0, areaX1)
        && y >= Math.min(areaY0, areaY1) && y <= Math.max(areaY0, areaY1);
  }
}
