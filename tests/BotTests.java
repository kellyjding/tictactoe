import java.util.*;
import static java.util.Arrays.asList;

public class BotTests {
  static final BlockType HAT = BlockType.HAT, WIN = BlockType.WIN, BLOCK = BlockType.BLOCK,
      CENTER = BlockType.CENTER, CORNER = BlockType.CORNER, EDGE = BlockType.EDGE,
      RANDOM = BlockType.RANDOM, UNKNOWN = BlockType.UNKNOWN;

  static BotTrace run(String board, BlockType... program) {
    return run(board, 42, program);
  }

  static BotTrace run(String board, long seed, BlockType... program) {
    return Bot.decide(asList(program), Game.fromString(board), 'O', new Random(seed));
  }

  static void run() {
    // Robot is O. In this board O can win at 3 (top row) and X threatens 6 (middle row).
    String winOrBlock = "OO./XX./...";

    TestRunner.test("takes a win over a block", () -> {
      BotTrace t = run(winOrBlock, HAT, WIN, BLOCK);
      TestRunner.eq(3, t.square, "plays winning square");
      TestRunner.eq(1, t.firedIndex, "WIN fired");
    });
    TestRunner.test("order matters: BLOCK above WIN blocks instead", () -> {
      BotTrace t = run(winOrBlock, HAT, BLOCK, WIN);
      TestRunner.eq(6, t.square, "plays blocking square");
      TestRunner.eq(BLOCK, t.firedType, "BLOCK fired");
    });
    TestRunner.test("blocks when it cannot win", () -> {
      BotTrace t = run("XX./O../...", HAT, WIN, BLOCK, RANDOM);
      TestRunner.eq(3, t.square, "blocks at 3");
      TestRunner.eq(2, t.firedIndex, "BLOCK fired, WIN did not");
      TestRunner.check(t.steps.get(0).contains("no"), "trace says WIN did not apply: " + t.steps);
    });
    TestRunner.test("double threat: blocks lowest and says so", () -> {
      BotTrace t = run("XX./.O./X..", HAT, BLOCK);
      TestRunner.eq(3, t.square, "blocks 3");
      TestRunner.check(t.summary.contains("[3, 4]") || t.summary.contains("can only block one"), t.summary);
    });
    TestRunner.test("center: plays 5 if free, falls through if taken", () -> {
      TestRunner.eq(5, run(".../.../...", HAT, CENTER).square, "free center");
      BotTrace t = run("X../.X./...", HAT, CENTER, CORNER);
      TestRunner.eq(CORNER, t.firedType, "falls through to CORNER");
    });
    TestRunner.test("corner: only free corners, falls through when none", () -> {
      for (long seed = 0; seed < 50; seed++) {
        int sq = run("X../.../..O", seed, HAT, CORNER).square;
        TestRunner.check(sq == 3 || sq == 7, "seed " + seed + " picked free corner, got " + sq);
      }
      BotTrace t = run("X.O/.../O.X", HAT, CORNER, EDGE);
      TestRunner.eq(EDGE, t.firedType, "no corners -> EDGE");
    });
    TestRunner.test("edge: only free edges, falls through when none", () -> {
      for (long seed = 0; seed < 50; seed++) {
        int sq = run(".X./O.X/...", seed, HAT, EDGE).square;
        TestRunner.eq(8, sq, "only edge 8 is free (seed " + seed + ")");
      }
      BotTrace t = run(".X./O.X/.O.", HAT, EDGE, CENTER);
      TestRunner.eq(5, t.square, "no edges -> CENTER");
    });
    TestRunner.test("random always applies on a non-full board", () -> {
      for (long seed = 0; seed < 50; seed++) {
        Game g = Game.fromString("XOX/OX./...");
        BotTrace t = Bot.decide(asList(HAT, RANDOM), g, 'O', new Random(seed));
        TestRunner.check(t.moved() && g.isFree(t.square), "seed " + seed + " picked free square " + t.square);
      }
    });
    TestRunner.test("same seed, same move", () -> {
      TestRunner.eq(run(".../.../...", 7, HAT, RANDOM).square, run(".../.../...", 7, HAT, RANDOM).square, "deterministic");
    });
    TestRunner.test("nothing applies -> no move with reason", () -> {
      BotTrace t = run("X../.O./...", HAT, CENTER);
      TestRunner.eq(-1, t.square, "no move");
      TestRunner.check(t.summary.contains("no block applied"), t.summary);
      TestRunner.check(run(".../.../...", HAT).summary.contains("no blocks under it"), "hat alone");
    });
    TestRunner.test("no hat -> no move", () -> {
      BotTrace t = run(".../.../...", WIN, CENTER, RANDOM);
      TestRunner.eq(-1, t.square, "no move without hat");
      TestRunner.check(t.summary.contains("no hat"), t.summary);
      TestRunner.check(Bot.decide(new ArrayList<BlockType>(), new Game(), 'O', new Random(1)).summary.contains("no hat"), "empty program");
    });
    TestRunner.test("game over -> no move", () -> {
      TestRunner.check(run("XXX/OO./...", HAT, RANDOM).summary.contains("X has won"), "winner");
      TestRunner.check(run("XOX/XOO/OXX", HAT, RANDOM).summary.contains("full"), "full");
    });
    TestRunner.test("unknown blocks and extra hats are skipped", () -> {
      BotTrace t = run(".../.../...", HAT, UNKNOWN, HAT, CENTER);
      TestRunner.eq(5, t.square, "center after skips");
      TestRunner.eq(3, t.firedIndex, "index counts skipped blocks");
      TestRunner.eq(3, t.steps.size(), "trace has a line per block");
    });
    TestRunner.test("blocks after RANDOM are unreachable", () -> {
      Program p = Program.ofTypes(HAT, CENTER, RANDOM, WIN, BLOCK);
      TestRunner.check(!p.blocks.get(2).unreachable, "RANDOM itself is reachable");
      TestRunner.check(p.blocks.get(3).unreachable && p.blocks.get(4).unreachable, "after RANDOM greyed");
      // WIN is available but sits below RANDOM, so it never runs.
      BotTrace t = Bot.decide(p, Game.fromString("OO./XX./X.."), 'O', new Random(3));
      TestRunner.eq(RANDOM, t.firedType, "RANDOM fires before unreachable WIN");
    });
      TestRunner.test("Max explains its move in plain words", () -> {
      BotTrace t = run("OO./XX./...", HAT, WIN, BLOCK);
      TestRunner.eq("I'd play square 3 because it gets me three in a row!", MaxSays.plan(t), "win plan");
      BotTrace b = run("O../XX./...", HAT, WIN, BLOCK);
      TestRunner.eq(asList(WIN, BLOCK), b.checked, "checked WIN then BLOCK");
      TestRunner.eq("I played square 6 because it stops you from getting three in a row.", MaxSays.played(b), "block");
      BotTrace two = run("X.X/O../X..", HAT, BLOCK);
      TestRunner.check(MaxSays.plan(two).contains("two ways to win"), MaxSays.plan(two));
      BotTrace c = run(".../.X./...", HAT, CENTER, CORNER);
      TestRunner.check(MaxSays.plan(c).contains("a corner is free"), MaxSays.plan(c));
      BotTrace r = run(".../.X./...", HAT, CENTER, RANDOM);
      TestRunner.check(MaxSays.played(r).contains("none of my other rules"), MaxSays.played(r));
      TestRunner.check(MaxSays.plan(run(".../.../...", HAT)).contains("Give me some rules"), "hat alone");
      TestRunner.check(MaxSays.plan(run(".../.../...", CENTER)).contains("on Max's turn"), "no hat");
      TestRunner.check(MaxSays.plan(run(".../.X./...", HAT, CENTER)).contains("stuck"), "no rule applies");
    });
}
}
