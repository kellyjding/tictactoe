import java.util.*;
import static java.util.Arrays.asList;

public class GameTests {
  static void run() {
    TestRunner.test("fromString / toString round trip", () -> {
      Game g = Game.fromString("XO./.X./..O");
      TestRunner.eq("XO./.X./..O", g.toString(), "round trip");
      TestRunner.eq('X', g.get(1), "square 1");
      TestRunner.eq('O', g.get(9), "square 9");
    });
    TestRunner.test("win detection: row, column, diagonal", () -> {
      TestRunner.eq('X', Game.fromString("XXX/OO./...").winner(), "row");
      TestRunner.eq('O', Game.fromString("OX./OX./O..").winner(), "column");
      TestRunner.eq('X', Game.fromString("X.O/.XO/..X").winner(), "diagonal");
      TestRunner.eq(Game.EMPTY, Game.fromString("XO./.../...").winner(), "none");
    });
    TestRunner.test("winning moves", () -> {
      Game g = Game.fromString("XX./O../O..");
      TestRunner.eq(asList(3), g.winningMoves('X'), "X completes top row");
      TestRunner.eq(asList(1), Game.fromString(".X./O../O..").winningMoves('O'), "O completes left column");
      TestRunner.eq(asList(3, 4), Game.fromString("XX./.../X..").winningMoves('X'), "two threats sorted");
    });
    TestRunner.test("free squares and full board", () -> {
      Game g = Game.fromString("XOX/XOO/OX.");
      TestRunner.eq(asList(9), g.freeSquares(), "one free");
      TestRunner.check(!g.isFull(), "not full");
      g.set(9, 'X');
      TestRunner.check(g.isFull(), "full");
    });
    TestRunner.test("cycle and turn by count", () -> {
      Game g = new Game();
      TestRunner.eq('X', g.turnByCount(), "X starts");
      g.cycle(5);
      TestRunner.eq('X', g.get(5), "empty -> X");
      TestRunner.eq('O', g.turnByCount(), "O next");
      g.cycle(5);
      TestRunner.eq('O', g.get(5), "X -> O");
      g.cycle(5);
      TestRunner.check(g.isFree(5), "O -> empty");
    });
  }
}
