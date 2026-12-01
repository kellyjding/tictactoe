import java.util.*;

/**
 * Turns the markers seen each frame into an ordered program.
 *
 * Per frame:
 *  1. Keep block markers inside the program area (X pieces and anything outside are ignored).
 *  2. Debounce them with a MarkerTracker (join after joinMs, leave after leaveMs).
 *  3. Build the stack from joined blocks: the leftmost hat, then repeatedly the nearest
 *     block further along the stack that is within crossTolerance of the hat sideways and
 *     within maxGap of the previous block. Blocks before the hat are ignored.
 *  4. Commit: the candidate becomes the committed program once its ID order has been
 *     unchanged for stableMs.
 *
 * Time is passed in, never read from a clock, so the parser can be unit-tested.
 */
public class ProgramParser {
  private final BlockCatalog catalog;
  private final ParserConfig cfg;
  private final MarkerTracker tracker;
  private Program committed = Program.none();
  private String pendingKey = null;
  private long pendingSince = 0;

  public ProgramParser(BlockCatalog catalog, ParserConfig cfg) {
    this.catalog = catalog;
    this.cfg = cfg;
    this.tracker = new MarkerTracker(catalog::typeOf, cfg);
  }

  public ParserConfig config() {
    return cfg;
  }

  public Program committed() {
    return committed;
  }

  /** Current block tracks (joined and still-appearing), for drawing and diagnostics. */
  public List<MarkerTracker.Track> tracks() {
    return tracker.tracks();
  }

  public void reset() {
    tracker.clear();
    committed = Program.none();
    pendingKey = null;
  }

  public ParseResult update(List<Marker> markers, long now) {
    List<Marker> dets = new ArrayList<>();
    for (Marker m : markers) {
      if (cfg.inArea(m.x, m.y) && !catalog.isXPiece(m.id)) dets.add(m);
    }
    tracker.update(dets, now);

    List<MarkerTracker.Track> present = new ArrayList<>();
    int appearing = 0, missing = 0, unknown = 0;
    for (MarkerTracker.Track t : tracker.tracks()) {
      if (!t.joined) { appearing++; continue; }
      present.add(t);
      if (!t.seenNow) missing++;
      if (t.type == BlockType.UNKNOWN) unknown++;
    }
    List<MarkerTracker.Track> hats = new ArrayList<>();
    for (MarkerTracker.Track t : present) if (t.type == BlockType.HAT) hats.add(t);
    hats.sort((a, b) -> v(a) != v(b) ? Float.compare(v(a), v(b)) : Float.compare(u(a), u(b)));

    List<MarkerTracker.Track> chain = new ArrayList<>();
    if (!hats.isEmpty()) {
      MarkerTracker.Track hat = hats.get(0);
      chain.add(hat);
      MarkerTracker.Track cur = hat;
      while (true) {
        MarkerTracker.Track best = null;
        for (MarkerTracker.Track t : present) {
          if (chain.contains(t)) continue;
          float du = u(t) - u(cur);
          if (du <= 0 || du > cfg.maxGap) continue;
          if (Math.abs(v(t) - v(hat)) > cfg.crossTolerance) continue;
          if (best == null || u(t) < u(best)) best = t;
        }
        if (best == null) break;
        chain.add(best);
        cur = best;
      }
    }
    List<String> looseReasons = new ArrayList<>();
    if (!chain.isEmpty()) {
      MarkerTracker.Track hat = chain.get(0);
      for (MarkerTracker.Track t : present) {
        if (!chain.contains(t)) looseReasons.add(looseReason(t, hat, chain));
      }
    }

    List<ProgramBlock> pbs = new ArrayList<>();
    for (MarkerTracker.Track t : chain) pbs.add(new ProgramBlock(t.fid, t.type, catalog.labelFor(t.fid), t.x, t.y));
    Program candidate = new Program(pbs);

    String key = candidate.key();
    if (!key.equals(pendingKey)) {
      pendingKey = key;
      pendingSince = now;
    }
    if (key.equals(committed.key())) {
      committed = candidate;  // same order; refresh positions
    } else if (now - pendingSince >= cfg.stableMs) {
      committed = candidate;
    }
    boolean stable = key.equals(committed.key());
    long msUntil = stable ? 0 : Math.max(0, cfg.stableMs - (now - pendingSince));

    return new ParseResult(committed, candidate, stable, msUntil, hats.size(), unknown,
                           present.size() - chain.size(), present.size(), appearing, missing, looseReasons);
  }

  /** Why a joined block is not part of the hat's stack, e.g. "\"if center is free, play center\" (id 8): 0.15 sideways from the hat (limit 0.12)". */
  private String looseReason(MarkerTracker.Track t, MarkerTracker.Track hat, List<MarkerTracker.Track> chain) {
    String name = t.type == BlockType.UNKNOWN
        ? catalog.labelFor(t.fid) + ": "
        : "\"" + catalog.labelFor(t.fid) + "\" (id " + t.fid + "): ";
    if (t.type == BlockType.HAT) return name + "a second hat, not in the stack being read";
    if (u(t) <= u(hat)) return name + "above the hat";
    float side = Math.abs(v(t) - v(hat));
    if (side > cfg.crossTolerance) {
      return name + String.format("%.2f sideways from the hat (limit %.2f)", side, cfg.crossTolerance);
    }
    float prevU = u(hat);
    for (MarkerTracker.Track c : chain) if (u(c) < u(t)) prevU = Math.max(prevU, u(c));
    return name + String.format("gap of %.2f after the block above it (limit %.2f)", u(t) - prevU, cfg.maxGap);
  }

  /** Position along the reading direction (increases from first block to last). */
  private float u(MarkerTracker.Track t) {
    float a = cfg.horizontal ? t.x : t.y;
    return cfg.flip ? 1f - a : a;
  }

  /** Position across the reading direction. */
  private float v(MarkerTracker.Track t) {
    return cfg.horizontal ? t.y : t.x;
  }
}
