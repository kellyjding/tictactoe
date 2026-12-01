import java.util.*;
import java.util.function.IntFunction;

/**
 * Debounces markers into tracks. Each frame, markers are matched to tracks with the same
 * fiducial ID (nearest first), so a block or piece keeps its identity even when the camera
 * gives it a new TUIO session ID. A track joins after being seen for joinMs and leaves after
 * being missing for leaveMs (keeping its last position meanwhile).
 * Used by ProgramParser (blocks) and BoardReader (X pieces).
 */
public class MarkerTracker {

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

  private final IntFunction<BlockType> typeOf;
  private final ParserConfig cfg;
  private final List<Track> tracks = new ArrayList<>();

  public MarkerTracker(IntFunction<BlockType> typeOf, ParserConfig cfg) {
    this.typeOf = typeOf;
    this.cfg = cfg;
  }

  public List<Track> tracks() {
    return Collections.unmodifiableList(tracks);
  }

  public void clear() {
    tracks.clear();
  }

  /** dets: this frame's markers, already filtered to the ones this tracker cares about. */
  public void update(List<Marker> dets, long now) {
    for (Track t : tracks) t.seenNow = false;
    match(dets, now);
    Iterator<Track> it = tracks.iterator();
    while (it.hasNext()) {
      Track t = it.next();
      if (t.seenNow) {
        if (!t.joined && now - t.firstSeenMs >= cfg.joinMs) t.joined = true;
      } else if (now - t.lastSeenMs >= cfg.leaveMs) {
        it.remove();
      }
    }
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
      if (!used[i]) tracks.add(new Track(dets.get(i), typeOf.apply(dets.get(i).id), now));
    }
  }
}
