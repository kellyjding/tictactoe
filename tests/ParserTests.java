import java.util.*;
import static java.util.Arrays.asList;

public class ParserTests {
  static final BlockType HAT = BlockType.HAT, WIN = BlockType.WIN, BLOCK = BlockType.BLOCK,
      CENTER = BlockType.CENTER, CORNER = BlockType.CORNER, RANDOM = BlockType.RANDOM,
      UNKNOWN = BlockType.UNKNOWN;
  // IDs from BlockCatalog.defaults(): X pieces 0-4, blocks 5-11
  static final int ID_HAT = 5, ID_WIN = 6, ID_BLOCK = 7, ID_CENTER = 8, ID_CORNER = 9, ID_RANDOM = 11;
  static final int ID_X_PIECE = 0;

  /** A parser plus a fake clock advancing in ~30 fps frames. */
  static class Rig {
    final ProgramParser parser;
    long now = 0;
    ParseResult last;

    Rig(ParserConfig cfg) {
      parser = new ProgramParser(BlockCatalog.defaults(), cfg);
    }

    Rig() {
      this(wholeCamera());
    }

    /** Feed the same markers every 33 ms for durationMs. */
    ParseResult run(long durationMs, Marker... ms) {
      long end = now + durationMs;
      do {
        last = parser.update(asList(ms), now);
        now += 33;
      } while (now <= end);
      return last;
    }

    ParseResult settle(Marker... ms) {
      return run(1500, ms);
    }
  }

  /** Whole camera as program area, with tight limits so tolerance/gap tests are meaningful. */
  static ParserConfig wholeCamera() {
    ParserConfig c = new ParserConfig();
    c.areaX0 = 0; c.areaY0 = 0; c.areaX1 = 1; c.areaY1 = 1;
    c.crossTolerance = 0.05f;
    c.maxGap = 0.12f;
    return c;
  }

  static Marker m(int id, double x, double y) {
    return new Marker(id, id, (float) x, (float) y, 0f, 0);
  }

  static List<BlockType> types(ParseResult r) {
    return r.committed.types();
  }

  static void run() {
    TestRunner.test("orders a vertical stack top to bottom", () -> {
      ParseResult r = new Rig().settle(m(ID_CENTER, 0.3, 0.4), m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3));
      TestRunner.eq(asList(HAT, WIN, CENTER), types(r), "order");
      TestRunner.check(r.stable, "stable");
      TestRunner.check(r.status().contains("program stable"), r.status());
    });
    TestRunner.test("blocks above the hat are ignored", () -> {
      ParseResult r = new Rig().settle(m(ID_WIN, 0.3, 0.3), m(ID_HAT, 0.3, 0.4), m(ID_CENTER, 0.3, 0.5));
      TestRunner.eq(asList(HAT, CENTER), types(r), "WIN above hat ignored");
      TestRunner.eq(1, r.looseCount, "WIN counted as loose");
    });
    TestRunner.test("flip reverses the reading direction", () -> {
      ParserConfig c = wholeCamera();
      c.flip = true;
      ParseResult r = new Rig(c).settle(m(ID_HAT, 0.3, 0.8), m(ID_WIN, 0.3, 0.7), m(ID_CENTER, 0.3, 0.6));
      TestRunner.eq(asList(HAT, WIN, CENTER), types(r), "bottom-up order");
    });
    TestRunner.test("horizontal axis reads left to right", () -> {
      ParserConfig c = wholeCamera();
      c.horizontal = true;
      ParseResult r = new Rig(c).settle(m(ID_BLOCK, 0.4, 0.5), m(ID_HAT, 0.2, 0.5), m(ID_WIN, 0.3, 0.51));
      TestRunner.eq(asList(HAT, WIN, BLOCK), types(r), "left-to-right order");
    });
    TestRunner.test("cross tolerance: slightly off joins, far off does not", () -> {
      ParseResult r = new Rig().settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.34, 0.3), m(ID_CENTER, 0.37, 0.4));
      TestRunner.eq(asList(HAT, WIN), types(r), "0.04 off joins, 0.07 off does not (tolerance 0.05)");
      TestRunner.eq(1, r.looseCount, "far one is loose");
    });
    TestRunner.test("tolerance is measured from the hat, not the previous block", () -> {
      // Each block drifts 0.03 right: 0.03 from its neighbour but 0.06 from the hat.
      ParseResult r = new Rig().settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.33, 0.3), m(ID_CENTER, 0.36, 0.4));
      TestRunner.eq(asList(HAT, WIN), types(r), "drifting stack stops");
    });
    TestRunner.test("max gap: chain stops at a big gap", () -> {
      ParseResult r = new Rig().settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3), m(ID_CENTER, 0.3, 0.5), m(ID_BLOCK, 0.3, 0.6));
      TestRunner.eq(asList(HAT, WIN), types(r), "0.2 gap breaks the stack");
      TestRunner.eq(2, r.looseCount, "blocks after the gap are loose");
    });
    TestRunner.test("unknown IDs show in the program and the status", () -> {
      ParseResult r = new Rig().settle(m(ID_HAT, 0.3, 0.2), m(99, 0.3, 0.3), m(ID_CENTER, 0.3, 0.4));
      TestRunner.eq(asList(HAT, UNKNOWN, CENTER), types(r), "unknown kept in place");
      TestRunner.eq("unknown block (id 99)", r.committed.blocks.get(1).label, "label");
      TestRunner.check(r.status().contains("1 unknown block"), r.status());
    });
    TestRunner.test("missing hat: empty program and status says so", () -> {
      ParseResult r = new Rig().settle(m(ID_WIN, 0.3, 0.3), m(ID_CENTER, 0.3, 0.4));
      TestRunner.check(!r.committed.hasHat, "no hat");
      TestRunner.eq(0, r.committed.size(), "empty program");
      TestRunner.check(r.status().contains("no hat block"), r.status());
    });
    TestRunner.test("markers outside the program area are ignored", () -> {
      ParserConfig c = new ParserConfig();  // default area x 0.5..1 (board is on the left)
      c.crossTolerance = 0.1f;
      c.maxGap = 0.12f;
      Rig rig = new Rig(c);
      ParseResult r = rig.settle(m(ID_HAT, 0.55, 0.2), m(ID_WIN, 0.48, 0.3), m(ID_CENTER, 0.1, 0.9));
      TestRunner.eq(asList(HAT), types(r), "block just outside area not added");
      TestRunner.eq(1, r.presentCount, "outside markers not counted");
      r = new Rig(c).settle(m(ID_HAT, 0.4, 0.2), m(ID_WIN, 0.6, 0.3));
      TestRunner.check(!r.committed.hasHat, "hat outside area -> no hat");
    });
    TestRunner.test("two hats: leftmost wins and status says so", () -> {
      ParseResult r = new Rig().settle(m(ID_HAT, 0.4, 0.2), m(ID_CENTER, 0.4, 0.3), m(ID_HAT, 0.1, 0.2), m(ID_WIN, 0.1, 0.3));
      TestRunner.eq(asList(HAT, WIN), types(r), "leftmost hat's stack");
      TestRunner.check(r.committed.blocks.get(0).x < 0.2f, "left hat used");
      TestRunner.check(r.status().contains("2 hats"), r.status());
    });
    TestRunner.test("two physical copies of the same ID both count", () -> {
      ParseResult r = new Rig().settle(m(ID_HAT, 0.3, 0.2), m(ID_CORNER, 0.3, 0.3), m(ID_CORNER, 0.3, 0.4));
      TestRunner.eq(asList(HAT, CORNER, CORNER), types(r), "both corners");
    });
    TestRunner.test("debounce: join after ~300 ms, commit after a further ~500 ms", () -> {
      Rig rig = new Rig();
      rig.settle(m(ID_HAT, 0.3, 0.2));
      Marker[] both = {m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3)};
      ParseResult r = rig.run(250, both);
      TestRunner.eq(asList(HAT), r.candidate.types(), "not joined at 250 ms");
      TestRunner.eq(1, r.appearingCount, "reported as appearing");
      r = rig.run(200, both);  // ~450 ms
      TestRunner.eq(asList(HAT, WIN), r.candidate.types(), "joined by 450 ms");
      TestRunner.eq(asList(HAT), types(r), "not committed yet");
      TestRunner.check(!r.stable && r.status().contains("settling"), r.status());
      r = rig.run(450, both);  // ~900 ms
      TestRunner.eq(asList(HAT, WIN), types(r), "committed by 900 ms");
    });
    TestRunner.test("debounce: a 200 ms dropout changes nothing", () -> {
      Rig rig = new Rig();
      Marker[] stack = {m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3), m(ID_CENTER, 0.3, 0.4)};
      rig.settle(stack);
      ParseResult r = rig.run(200);  // nothing visible
      TestRunner.eq(asList(HAT, WIN, CENTER), r.candidate.types(), "candidate held during dropout");
      TestRunner.check(r.stable, "still stable");
      TestRunner.eq(3, r.missingCount, "reported missing");
      r = rig.run(100, stack);
      TestRunner.check(r.stable && r.missingCount == 0, "back with no change");
    });
    TestRunner.test("debounce: removed blocks leave after ~300 ms + ~500 ms", () -> {
      Rig rig = new Rig();
      rig.settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3));
      ParseResult r = rig.run(250, m(ID_HAT, 0.3, 0.2));
      TestRunner.eq(asList(HAT, WIN), types(r), "still there at 250 ms");
      r = rig.run(650, m(ID_HAT, 0.3, 0.2));
      TestRunner.eq(asList(HAT), types(r), "gone by 900 ms");
    });
    TestRunner.test("removing the hat disables the program", () -> {
      Rig rig = new Rig();
      rig.settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3));
      ParseResult r = rig.run(1000, m(ID_WIN, 0.3, 0.3));
      TestRunner.check(!r.committed.hasHat, "no hat after removal");
      TestRunner.check(r.status().contains("no hat block"), r.status());
    });
    TestRunner.test("hand wave (600 ms dropout) recovers within 1 s", () -> {
      Rig rig = new Rig();
      Marker[] stack = {m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3), m(ID_CENTER, 0.3, 0.4)};
      rig.settle(stack);
      rig.run(600);
      ParseResult r = rig.run(1000, stack);
      TestRunner.eq(asList(HAT, WIN, CENTER), types(r), "recovered");
      TestRunner.check(r.stable, "stable again");
    });
    TestRunner.test("swapping two blocks changes the order", () -> {
      Rig rig = new Rig();
      rig.settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3), m(ID_BLOCK, 0.3, 0.4));
      ParseResult r = rig.settle(m(ID_HAT, 0.3, 0.2), m(ID_BLOCK, 0.3, 0.3), m(ID_WIN, 0.3, 0.4));
      TestRunner.eq(asList(HAT, BLOCK, WIN), types(r), "swapped");
    });
    TestRunner.test("a new TUIO session ID for the same block is not a new block", () -> {
      Rig rig = new Rig();
      rig.settle(m(ID_HAT, 0.3, 0.2), m(ID_WIN, 0.3, 0.3));
      Marker reacquired = new Marker(ID_WIN, 555, 0.3f, 0.3f, 0f, 0);
      ParseResult r = rig.run(33, m(ID_HAT, 0.3, 0.2), reacquired);
      TestRunner.check(r.stable && r.appearingCount == 0, "matched to existing track");
    });
    TestRunner.test("default settings: blocks far apart in a column still form a stack", () -> {
      ParserConfig c = new ParserConfig();
      c.areaX0 = 0;
      ParseResult r = new Rig(c).settle(m(ID_HAT, 0.3, 0.1), m(ID_WIN, 0.38, 0.45), m(ID_CENTER, 0.25, 0.9));
      TestRunner.eq(asList(HAT, WIN, CENTER), types(r), "wide gaps and hand-held wobble");
      TestRunner.eq(0, r.looseCount, "nothing loose");
    });
    TestRunner.test("loose blocks come with a reason", () -> {
      ParseResult r = new Rig().settle(m(ID_WIN, 0.3, 0.1), m(ID_HAT, 0.3, 0.2), m(ID_CENTER, 0.4, 0.3),
                                       m(ID_BLOCK, 0.3, 0.3), m(ID_CORNER, 0.3, 0.6));
      TestRunner.eq(3, r.looseReasons.size(), "three loose: " + r.looseReasons);
      String all = String.join(" / ", r.looseReasons);
      TestRunner.check(all.contains("(id 6): above the hat"), all);
      TestRunner.check(all.contains("(id 8): 0.10 sideways from the hat (limit 0.05)"), all);
      TestRunner.check(all.contains("(id 9): gap of 0.30 after the block above it (limit 0.12)"), all);
    });
    TestRunner.test("X pieces in the program area are not blocks", () -> {
      ParseResult r = new Rig().settle(m(ID_HAT, 0.3, 0.2), m(ID_X_PIECE, 0.3, 0.25), m(ID_WIN, 0.3, 0.3));
      TestRunner.eq(asList(HAT, WIN), types(r), "X piece skipped");
      TestRunner.eq(0, r.unknownCount, "not counted as unknown");
    });
    TestRunner.test("camera mirroring flips coordinates before parsing", () -> {
      CameraTransform tf = new CameraTransform();
      Marker m = new Marker(1, 7, 0.2f, 0.3f, 0.5f, 0);
      TestRunner.check(tf.apply(m) == m, "no mirroring = unchanged");
      tf.mirrorX = true;
      Marker mx = tf.apply(m);
      TestRunner.check(Math.abs(mx.x - 0.8f) < 1e-6 && Math.abs(mx.y - 0.3f) < 1e-6, "mirrorX flips x only");
      TestRunner.check(mx.angle >= 0 && mx.angle < 2 * Math.PI, "angle stays in 0..2pi");
      tf.mirrorX = false;
      tf.mirrorY = true;
      TestRunner.check(Math.abs(tf.apply(m).y - 0.7f) < 1e-6, "mirrorY flips y");
      // A stack read upside down by a mirrored camera reads correctly after mirrorY.
      Rig rig = new Rig();
      ParseResult r = rig.settle(tf.apply(m(ID_HAT, 0.3, 0.8)), tf.apply(m(ID_WIN, 0.3, 0.7)));
      TestRunner.eq(asList(HAT, WIN), types(r), "order after mirrorY");
    });
    TestRunner.test("60 s of position jitter never flips the order", () -> {
      Rig rig = new Rig();
      Random noise = new Random(1);
      float[][] pos = {{ID_HAT, 0.3f, 0.2f}, {ID_WIN, 0.3f, 0.3f}, {ID_BLOCK, 0.3f, 0.4f}, {ID_RANDOM, 0.3f, 0.5f}};
      String firstKey = null;
      int changes = 0;
      for (int frame = 0; frame < 60 * 30; frame++) {
        List<Marker> ms = new ArrayList<>();
        for (float[] p : pos) {
          if (noise.nextFloat() < 0.05f) continue;  // 5% of frames missed
          ms.add(new Marker((int) p[0], (int) p[0], p[1] + (float) noise.nextGaussian() * 0.005f,
                            p[2] + (float) noise.nextGaussian() * 0.005f, 0f, rig.now));
        }
        ParseResult r = rig.parser.update(ms, rig.now);
        rig.now += 33;
        if (frame > 45) {
          if (firstKey == null) firstKey = r.committed.key();
          else if (!firstKey.equals(r.committed.key())) changes++;
        }
      }
      TestRunner.eq("5,6,7,11", firstKey, "committed order");
      TestRunner.eq(0, changes, "order changes");
    });
  }
}
