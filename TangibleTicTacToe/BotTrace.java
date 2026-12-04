import java.util.*;

/** What the bot decided and why: one line per block it evaluated. */
public class BotTrace {
  /** Chosen square 1-9, or -1 for no move. */
  public int square = -1;
  /** Index in the program (hat = 0) of the block that fired, or -1. */
  public int firedIndex = -1;
  public BlockType firedType = null;
  public String summary = "";
  public final List<String> steps = new ArrayList<>();
  /** The rule blocks checked, in order; the last one is the one that fired if there was a move. */
  public final List<BlockType> checked = new ArrayList<>();
  /** Opponent's winning squares when BLOCK fired (more than one means only one could be blocked). */
  public int threats = 0;

  public boolean moved() {
    return square > 0;
  }

  BotTrace noMove(String reason) {
    summary = "no move: " + reason;
    return this;
  }

  void step(int index, BlockType type, String text) {
    steps.add("block " + index + ": " + text);
    if (type != BlockType.HAT && type != BlockType.UNKNOWN) checked.add(type);
  }

  BotTrace fire(int index, BlockType type, int sq, String why) {
    square = sq;
    firedIndex = index;
    firedType = type;
    step(index, type, "YES - play " + sq + " (" + why + ")");
    summary = "block " + index + " fired: play " + sq + " - " + why;
    return this;
  }
}
