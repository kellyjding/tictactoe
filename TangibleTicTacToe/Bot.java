import java.util.*;

/**
 * Runs a block program against a board. After the hat, blocks are evaluated in order;
 * the first whose condition holds picks the move and the rest do not run.
 */
public class Bot {

  public static BotTrace decide(Program program, Game game, char robot, Random rng) {
    return decide(program.types(), game, robot, rng);
  }

  public static BotTrace decide(List<BlockType> program, Game game, char robot, Random rng) {
    BotTrace tr = new BotTrace();
    if (program.isEmpty() || program.get(0) != BlockType.HAT) {
      return tr.noMove("no hat block (\"on Max's turn\" must be at the top of the stack)");
    }
    char opp = Game.other(robot);
    if (game.winner() != Game.EMPTY) return tr.noMove("game over - " + game.winner() + " has won");
    if (game.isFull()) return tr.noMove("game over - board is full");

    for (int i = 1; i < program.size(); i++) {
      BlockType t = program.get(i);
      switch (t) {
        case HAT:
          tr.step(i, t, "extra hat - ignored");
          break;
        case UNKNOWN:
          tr.step(i, t, "unknown block - skipped");
          break;
        case WIN: {
          List<Integer> ws = game.winningMoves(robot);
          if (ws.isEmpty()) {
            tr.step(i, t, "no - Max can't get three in a row");
            break;
          }
          return tr.fire(i, t, ws.get(0), "Max gets three in a row" + alsoText(ws));
        }
        case BLOCK: {
          List<Integer> threats = game.winningMoves(opp);
          if (threats.isEmpty()) {
            tr.step(i, t, "no - you can't win next turn");
            break;
          }
          String why = threats.size() > 1
              ? "opponent threatens " + threats + "; can only block one"
              : "opponent would win there";
          tr.threats = threats.size();
          return tr.fire(i, t, threats.get(0), why);
        }
        case CENTER:
          if (!game.isFree(Game.CENTER)) {
            tr.step(i, t, "no - center is taken");
            break;
          }
          return tr.fire(i, t, Game.CENTER, "center is free");
        case CORNER: {
          List<Integer> free = game.freeAmong(Game.CORNERS);
          if (free.isEmpty()) {
            tr.step(i, t, "no - all corners taken");
            break;
          }
          return tr.fire(i, t, pick(free, rng), "random pick from free corners " + free);
        }
        case EDGE: {
          List<Integer> free = game.freeAmong(Game.EDGES);
          if (free.isEmpty()) {
            tr.step(i, t, "no - all edges taken");
            break;
          }
          return tr.fire(i, t, pick(free, rng), "random pick from free edges " + free);
        }
        case RANDOM: {
          List<Integer> free = game.freeSquares();  // never empty: full board handled above
          return tr.fire(i, t, pick(free, rng), "random pick from free squares " + free);
        }
      }
    }
    String hint = program.contains(BlockType.RANDOM) ? "" : " (add \"play random square\" at the bottom to always move)";
    return tr.noMove(program.size() == 1 ? "the hat has no blocks under it" : "no block applied" + hint);
  }

  private static int pick(List<Integer> options, Random rng) {
    return options.get(rng.nextInt(options.size()));
  }

  private static String alsoText(List<Integer> ws) {
    return ws.size() > 1 ? " (also winning: " + ws.subList(1, ws.size()) + ")" : "";
  }
}
