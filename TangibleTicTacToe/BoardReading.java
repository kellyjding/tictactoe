import java.util.*;

/** What BoardReader.update() returns each frame. */
public class BoardReading {
  /** Squares holding an X piece, after debounce and the stability wait. Drives the game. */
  public final Set<Integer> committed;
  /** Squares holding an X piece this frame (after per-piece debounce). */
  public final Set<Integer> candidate;
  public final boolean stable;
  public final long msUntilCommit;
  /** e.g. "2 X pieces on square 5" */
  public final List<String> problems;

  public BoardReading(Set<Integer> committed, Set<Integer> candidate, boolean stable, long msUntilCommit,
                      List<String> problems) {
    this.committed = Collections.unmodifiableSet(new TreeSet<>(committed));
    this.candidate = Collections.unmodifiableSet(new TreeSet<>(candidate));
    this.stable = stable;
    this.msUntilCommit = msUntilCommit;
    this.problems = Collections.unmodifiableList(new ArrayList<>(problems));
  }
}
