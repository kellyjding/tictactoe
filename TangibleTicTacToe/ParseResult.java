import java.util.*;

/** What ProgramParser.update() returns each frame. */
public class ParseResult {
  /** The program the bot uses: changes only after the stack has been stable for stableMs. */
  public final Program committed;
  /** What the stack looks like this frame (after per-marker debounce). */
  public final Program candidate;
  public final boolean stable;
  public final long msUntilCommit;
  public final int hatCount, unknownCount, looseCount, presentCount, appearingCount, missingCount;
  /** One line per detected block that is not in the stack, saying why. */
  public final List<String> looseReasons;

  public ParseResult(Program committed, Program candidate, boolean stable, long msUntilCommit,
                     int hatCount, int unknownCount, int looseCount, int presentCount,
                     int appearingCount, int missingCount, List<String> looseReasons) {
    this.looseReasons = Collections.unmodifiableList(new ArrayList<>(looseReasons));
    this.committed = committed;
    this.candidate = candidate;
    this.stable = stable;
    this.msUntilCommit = msUntilCommit;
    this.hatCount = hatCount;
    this.unknownCount = unknownCount;
    this.looseCount = looseCount;
    this.presentCount = presentCount;
    this.appearingCount = appearingCount;
    this.missingCount = missingCount;
  }

  private static String plural(int n, String word) {
    return n + " " + word + (n == 1 ? "" : "s");
  }

  /** e.g. "no hat block | 2 unknown blocks | program stable" */
  public String status() {
    List<String> parts = new ArrayList<>();
    if (!committed.hasHat) parts.add("no hat block");
    if (hatCount > 1) parts.add(hatCount + " hats - using leftmost");
    if (unknownCount > 0) parts.add(plural(unknownCount, "unknown block"));
    if (looseCount > 0) parts.add(plural(looseCount, "loose block") + " not in the stack");
    if (appearingCount > 0) parts.add(plural(appearingCount, "block") + " appearing");
    if (missingCount > 0) parts.add(plural(missingCount, "block") + " missing");
    parts.add(stable ? "program stable" : "settling (" + msUntilCommit + " ms)");
    return String.join(" | ", parts);
  }
}
