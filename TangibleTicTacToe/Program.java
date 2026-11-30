import java.util.*;

/** An ordered program: the hat first, then the blocks below it. Empty if there is no hat. */
public class Program {
  public final List<ProgramBlock> blocks;
  public final boolean hasHat;

  public Program(List<ProgramBlock> list) {
    this.blocks = Collections.unmodifiableList(new ArrayList<>(list));
    this.hasHat = !blocks.isEmpty() && blocks.get(0).type == BlockType.HAT;
    boolean afterRandom = false;
    for (int i = 0; i < blocks.size(); i++) {
      ProgramBlock b = blocks.get(i);
      b.unreachable = afterRandom;
      b.extraHat = i > 0 && b.type == BlockType.HAT;
      if (b.type == BlockType.RANDOM) afterRandom = true;
    }
  }

  public static Program none() {
    return new Program(new ArrayList<ProgramBlock>());
  }

  /** Convenience for tests: a program from types, with made-up IDs and positions. */
  public static Program ofTypes(BlockType... types) {
    List<ProgramBlock> list = new ArrayList<>();
    for (int i = 0; i < types.length; i++) {
      list.add(new ProgramBlock(100 + i, types[i], types[i].defaultLabel, 0f, i * 0.1f));
    }
    return new Program(list);
  }

  public List<BlockType> types() {
    List<BlockType> t = new ArrayList<>();
    for (ProgramBlock b : blocks) t.add(b.type);
    return t;
  }

  public int size() {
    return blocks.size();
  }

  /** Identity used for "has the program changed": the ordered list of fiducial IDs. */
  public String key() {
    if (!hasHat) return "-";
    StringBuilder sb = new StringBuilder();
    for (ProgramBlock b : blocks) {
      if (sb.length() > 0) sb.append(',');
      sb.append(b.fid);
    }
    return sb.toString();
  }

  /** e.g. "HAT > WIN > CENTER" */
  public String shortText() {
    if (!hasHat) return "(no hat)";
    StringBuilder sb = new StringBuilder();
    for (ProgramBlock b : blocks) {
      if (sb.length() > 0) sb.append(" > ");
      sb.append(b.type == BlockType.UNKNOWN ? "?" + b.fid : b.type.shortName);
    }
    return sb.toString();
  }
}
