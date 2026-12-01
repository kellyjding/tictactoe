import java.util.*;

/**
 * Reads which squares hold X pieces. Only X-piece IDs on the grid count. Pieces are
 * debounced like blocks (join/leave), and the set of squares commits after stableMs.
 */
public class BoardReader {
  private final BlockCatalog catalog;
  private final ParserConfig cfg;
  public final BoardArea area;
  private final MarkerTracker tracker;
  private Set<Integer> committed = new TreeSet<>();
  private String pendingKey = null;
  private long pendingSince = 0;

  public BoardReader(BlockCatalog catalog, ParserConfig cfg, BoardArea area) {
    this.catalog = catalog;
    this.cfg = cfg;
    this.area = area;
    this.tracker = new MarkerTracker(id -> BlockType.UNKNOWN, cfg);
  }

  public List<MarkerTracker.Track> tracks() {
    return tracker.tracks();
  }

  /** Forget everything (e.g. after recalibrating the grid). */
  public void clear() {
    tracker.clear();
    committed = new TreeSet<>();
    pendingKey = null;
  }

  public BoardReading update(List<Marker> markers, long now) {
    List<Marker> dets = new ArrayList<>();
    for (Marker m : markers) {
      if (catalog.isXPiece(m.id) && area.squareAt(m.x, m.y) > 0) dets.add(m);
    }
    tracker.update(dets, now);

    Map<Integer, Integer> counts = new TreeMap<>();
    for (MarkerTracker.Track t : tracker.tracks()) {
      if (!t.joined) continue;
      int sq = area.squareAt(t.x, t.y);
      if (sq > 0) counts.merge(sq, 1, Integer::sum);
    }
    List<String> problems = new ArrayList<>();
    for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
      if (e.getValue() > 1) problems.add(e.getValue() + " X pieces on square " + e.getKey());
    }
    Set<Integer> candidate = new TreeSet<>(counts.keySet());

    String key = candidate.toString();
    if (!key.equals(pendingKey)) {
      pendingKey = key;
      pendingSince = now;
    }
    if (!key.equals(committed.toString()) && now - pendingSince >= cfg.stableMs) committed = candidate;
    boolean stable = key.equals(committed.toString());
    long msUntil = stable ? 0 : Math.max(0, cfg.stableMs - (now - pendingSince));
    return new BoardReading(committed, candidate, stable, msUntil, problems);
  }
}
