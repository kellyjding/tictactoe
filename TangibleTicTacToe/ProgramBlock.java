/** One block in a parsed program. */
public class ProgramBlock {
  public final int fid;
  public final BlockType type;
  public final String label;
  public final float x, y;
  /** True if an earlier "play random square" means this block can never run. */
  public boolean unreachable;
  /** True for a second hat inside a stack (it does nothing). */
  public boolean extraHat;

  public ProgramBlock(int fid, BlockType type, String label, float x, float y) {
    this.fid = fid;
    this.type = type;
    this.label = label;
    this.x = x;
    this.y = y;
  }
}
