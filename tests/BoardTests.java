import java.util.*;
import static java.util.Arrays.asList;

public class BoardTests {
  static Marker m(int id, double x, double y) {
    return new Marker(id, id, (float) x, (float) y, 0f, 0);
  }

  /** Grid covering x 0.1..0.4, y 0.1..0.4: cells 0.1 wide, square 1 centered at (0.15, 0.15). */
  static BoardArea grid() {
    BoardArea a = new BoardArea();
    a.x0 = 0.1f; a.y0 = 0.1f; a.x1 = 0.4f; a.y1 = 0.4f;
    return a;
  }

  static class Rig {
    final BoardReader reader;
    long now = 0;

    Rig() {
      reader = new BoardReader(BlockCatalog.defaults(), new ParserConfig(), grid());
    }

    BoardReading run(long durationMs, Marker... ms) {
      BoardReading r;
      long end = now + durationMs;
      do {
        r = reader.update(asList(ms), now);
        now += 33;
      } while (now <= end);
      return r;
    }
  }

  static Set<Integer> set(Integer... sq) {
    return new TreeSet<>(asList(sq));
  }

  static void run() {
    TestRunner.test("catalog: X pieces 0-4, blocks 5-11, clashes reported", () -> {
      BlockCatalog c = BlockCatalog.defaults();
      TestRunner.check(c.isXPiece(0) && c.isXPiece(4) && !c.isXPiece(5), "pieces 0-4");
      TestRunner.eq(BlockType.HAT, c.typeOf(5), "hat is 5");
      TestRunner.eq(BlockType.RANDOM, c.typeOf(11), "random is 11");
      TestRunner.eq("X piece (id 2)", c.labelFor(2), "piece label");
      TestRunner.check(c.errors().isEmpty(), "no errors: " + c.errors());
      c.assign(3, BlockType.WIN);
      TestRunner.check(c.isXPiece(3) && c.errors().toString().contains("id 3"), "clash reported");
    });
    TestRunner.test("grid: points map to squares 1-9, off-grid is -1", () -> {
      BoardArea a = grid();
      TestRunner.eq(1, a.squareAt(0.15f, 0.15f), "square 1");
      TestRunner.eq(5, a.squareAt(0.25f, 0.25f), "square 5");
      TestRunner.eq(9, a.squareAt(0.39f, 0.39f), "square 9");
      TestRunner.eq(3, a.squareAt(0.35f, 0.12f), "square 3");
      TestRunner.eq(-1, a.squareAt(0.45f, 0.25f), "off grid");
    });
    TestRunner.test("calibrate from pieces on squares 1 and 9", () -> {
      BoardArea a = new BoardArea();
      a.calibrate(0.15f, 0.15f, 0.35f, 0.35f);
      TestRunner.check(Math.abs(a.x0 - 0.1f) < 1e-5 && Math.abs(a.y1 - 0.4f) < 1e-5, "corners " + a.x0 + "," + a.y1);
      TestRunner.eq(5, a.squareAt(0.25f, 0.25f), "center");
      // mirrored camera: square 1 appears at the right
      a.calibrate(0.35f, 0.15f, 0.15f, 0.35f);
      TestRunner.eq(1, a.squareAt(0.35f, 0.15f), "mirrored square 1");
      TestRunner.eq(3, a.squareAt(0.15f, 0.15f), "mirrored square 3");
    });
    TestRunner.test("reader: X pieces on the grid commit after debounce", () -> {
      Rig rig = new Rig();
      BoardReading r = rig.run(400, m(0, 0.25, 0.25));
      TestRunner.eq(set(), r.committed, "not committed at 400 ms");
      TestRunner.eq(set(5), r.candidate, "but seen");
      r = rig.run(600, m(0, 0.25, 0.25));
      TestRunner.eq(set(5), r.committed, "committed by 1 s");
      TestRunner.check(r.stable, "stable");
    });
    TestRunner.test("reader: ignores blocks, off-grid pieces; flags two in a square", () -> {
      Rig rig = new Rig();
      BoardReading r = rig.run(1200, m(5, 0.15, 0.15), m(1, 0.8, 0.8), m(2, 0.35, 0.35), m(3, 0.36, 0.34));
      TestRunner.eq(set(9), r.committed, "only the pieces on square 9");
      TestRunner.check(r.problems.toString().contains("2 X pieces on square 9"), r.problems.toString());
    });
    TestRunner.test("reader: a brief hand-over-board dropout changes nothing", () -> {
      Rig rig = new Rig();
      rig.run(1200, m(0, 0.15, 0.15), m(1, 0.25, 0.25));
      BoardReading r = rig.run(200);
      TestRunner.eq(set(1, 5), r.committed, "held");
      TestRunner.check(r.stable, "still stable");
    });

    TestRunner.test("match: turns alternate, X first", () -> {
      Match g = new Match();
      TestRunner.eq(Match.State.YOUR_TURN, g.state(), "start");
      g.setXSquares(set(1));
      TestRunner.eq(Match.State.ROBOT_TURN, g.state(), "after X");
      g.robotPlays(5);
      TestRunner.eq(Match.State.YOUR_TURN, g.state(), "after O");
      TestRunner.eq("X../.O./...", g.game().toString(), "board");
    });
    TestRunner.test("match: too many Xs, missing X, X on an O", () -> {
      Match g = new Match();
      g.setXSquares(set(1, 2));
      TestRunner.eq(Match.State.TOO_MANY_X, g.state(), "two Xs at start");
      TestRunner.check(g.message().contains("Clear the board"), g.message());
      g.setXSquares(set(1));
      g.robotPlays(5);
      g.setXSquares(set(1, 2, 3));
      TestRunner.eq(Match.State.TOO_MANY_X, g.state(), "two Xs in one turn");
      g.setXSquares(set());
      TestRunner.eq(Match.State.X_MISSING, g.state(), "X removed");
      g.setXSquares(set(5));
      TestRunner.eq(Match.State.CONFLICT, g.state(), "X on the O");
      TestRunner.check(g.message().contains("Square 5"), g.message());
      TestRunner.eq('O', g.game().get(5), "O stays");
    });
    TestRunner.test("match: game over and reset", () -> {
      Match g = new Match();
      g.setXSquares(set(1, 2, 3));
      g.robotPlays(4);
      g.robotPlays(5);
      TestRunner.eq(Match.State.OVER, g.state(), "X has a row");
      TestRunner.check(g.message().startsWith("You win!"), g.message());
      g.reset();
      g.setXSquares(set());
      TestRunner.eq(Match.State.YOUR_TURN, g.state(), "fresh game after pieces removed");
    });
    TestRunner.test("match + bot: robot answers on its turn", () -> {
      Match g = new Match();
      g.setXSquares(set(1));
      BotTrace t = Bot.decide(asList(BlockType.HAT, BlockType.CENTER), g.game(), Match.ROBOT, new Random(1));
      TestRunner.eq(5, t.square, "robot plays center");
      g.robotPlays(t.square);
      TestRunner.eq(Match.State.YOUR_TURN, g.state(), "back to you");
    });
  }
}
