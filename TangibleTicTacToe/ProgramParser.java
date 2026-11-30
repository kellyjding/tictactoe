import java.util.*;

/**
 * Turns the markers seen each frame into an ordered program.
 *
 * Per frame:
 *  1. Drop markers outside the program area.
 *  2. Match markers to tracks (same fiducial ID, nearest first), so a block keeps its
 *     identity even when the camera gives it a new TUIO session ID.
 *  3. Debounce: a track joins after being seen for joinMs, and leaves after being
 *     missing for leaveMs (it keeps its last position meanwhile).
 *  4. Build the stack from joined tracks: the leftmost hat, then repeatedly the nearest
 *     block further along the stack that is within crossTolerance of the hat and within
 *     maxGap of the previous block. Blocks before the hat are ignored.
 *  5. Commit: the candidate becomes the committed program once its ID order has been
 *     unchanged for stableMs.
 *
 * Time is passed in, never read from a clock, so the parser can be unit-tested.
 */
public class ProgramParser {

  public static class Track {
    public final int fid;
    public final BlockType type;
    public final long firstSeenMs;
    public long sessionId;
    public float x, y, angle;
    public long lastSeenMs;
    public boolean joined;
    public boolean seenNow;

    Track(Marker m, BlockType type, long now) {
      this.fid = m.id;
      this.type = type;
      this.firstSeenMs = now;
      update(m, now);
    }

    void update(Marker m, long now) {
      sessionId = m.sessionId;
      x = m.x;
      y = m.y;
      angle = m.angle;
      lastSeenMs = now;
      seenNow = true;
    }
  }

  private static class Pair {
    final int det;
    final Track track;
    final float dist;
    Pair(int det, Track track, float dist) {
      this.det = det;
      this.track = track;
      this.dist = dist;
    }
  }

  private final BlockCatalog catalog;
  private final ParserConfig cfg;
  private final List<Track> tracks = new ArrayList<>();
  private Program committed = Program.none();
  private String pendingKey = null;
  private long pendingSince = 0;

  public ProgramParser(BlockCatalog catalog, ParserConfig cfg) {
    this.catalog = catalog;
    this.cfg = cfg;
  }

  public ParserConfig config() {
    return cfg;
  }

  public Program committed() {
    return committed;
  }

  /** Current tracks (joined and still-appearing), for drawing and diagnostics. */
  public List<Track> tracks() {
    return Collections.unmodifiableList(tracks);
  }

  public void reset() {
    tracks.clear();
    committed = Program.none();
    pendingKey = null;
  }

  public ParseResult update(List<Marker> markers, long now) {
    // 1. Program area only.
    List<Marker> dets = new ArrayList<>();
    for (Marker m : markers) if (cfg.inArea(m.x, m.y)) dets.add(m);

    // 2. Match to tracks.
    for (Track t : tracks) t.seenNow = false;
    match(dets, now);

    // 3. Join / leave.
    Iterator<Track> it = tracks.iterator();
    while (it.hasNext()) {
      Track t = it.next();
      if (t.seenNow) {
        if (!t.joined && now - t.firstSeenMs >= cfg.joinMs) t.joined = true;
      } else if (now - t.lastSeenMs >= cfg.leaveMs) {
        it.remove();
      }
    }

    // 4. Build the stack.
    List<Track> present = new ArrayList<>();
    int appearing = 0, missing = 0, unknown = 0;
    for (Track t : tracks) {
      if (!t.joined) { appearing++; continue; }
      present.add(t);
      if (!t.seenNow) missing++;
      if (t.type == BlockType.UNKNOWN) unknown++;
    }
    List<Track> hats = new ArrayList<>();
    for (Track t : present) if (t.type == BlockType.HAT) hats.add(t);
    hats.sort((a, b) -> v(a) != v(b) ? Float.compare(v(a), v(b)) : Float.compare(u(a), u(b)));

    List<Track> chain = new ArrayList<>();
    if (!hats.isEmpty()) {
      Track hat = hats.get(0);
      chain.add(hat);
      Track cur = hat;
      while (true) {
        Track best = null;
        for (Track t : present) {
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
      Track hat = chain.get(0);
      for (Track t : present) {
        if (!chain.contains(t)) looseReasons.add(looseReason(t, hat, chain));
      }
    }

    List<ProgramBlock> pbs = new ArrayList<>();
    for (Track t : chain) pbs.add(new ProgramBlock(t.fid, t.type, catalog.labelFor(t.fid), t.x, t.y));
    Program candidate = new Program(pbs);

    // 5. Commit when stable.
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

  /** Why a joined block is not part of the hat's stack, e.g. "\"if center is free, play center\" (id 3): 0.15 sideways from the hat (limit 0.12)". */
  private String looseReason(Track t, Track hat, List<Track> chain) {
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
    for (Track c : chain) if (u(c) < u(t)) prevU = Math.max(prevU, u(c));
    return name + String.format("gap of %.2f after the block above it (limit %.2f)", u(t) - prevU, cfg.maxGap);
  }

  private void match(List<Marker> dets, long now) {
    List<Pair> pairs = new ArrayList<>();
    for (int i = 0; i < dets.size(); i++) {
      Marker m = dets.get(i);
      for (Track t : tracks) {
        if (t.fid != m.id) continue;
        float dx = t.x - m.x, dy = t.y - m.y;
        pairs.add(new Pair(i, t, dx * dx + dy * dy));
      }
    }
    pairs.sort((a, b) -> Float.compare(a.dist, b.dist));
    boolean[] used = new boolean[dets.size()];
    for (Pair p : pairs) {
      if (used[p.det] || p.track.seenNow) continue;
      p.track.update(dets.get(p.det), now);
      used[p.det] = true;
    }
    for (int i = 0; i < dets.size(); i++) {
      if (!used[i]) tracks.add(new Track(dets.get(i), catalog.typeOf(dets.get(i).id), now));
    }
  }

  /** Position along the reading direction (increases from first block to last). */
  private float u(Track t) {
    float a = cfg.horizontal ? t.x : t.y;
    return cfg.flip ? 1f - a : a;
  }

  /** Position across the reading direction. */
  private float v(Track t) {
    return cfg.horizontal ? t.y : t.x;
  }
}
