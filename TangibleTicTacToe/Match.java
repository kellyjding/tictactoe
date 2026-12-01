import java.util.*;

/**
 * One game: X squares come from the camera (the human's pieces), O squares are the
 * robot's moves, remembered here. Works out whose turn it is and what is wrong.
 */
public class Match {
  public enum State { YOUR_TURN, ROBOT_TURN, TOO_MANY_X, X_MISSING, CONFLICT, OVER }

  public static final char HUMAN = 'X', ROBOT = 'O';

  private final List<Integer> oMoves = new ArrayList<>();
  private final Set<Integer> xs = new TreeSet<>();

  public void setXSquares(Collection<Integer> squares) {
    xs.clear();
    xs.addAll(squares);
  }

  public void robotPlays(int sq) {
    if (!oMoves.contains(sq)) oMoves.add(sq);
  }

  public void reset() {
    oMoves.clear();
  }

  public List<Integer> oMoves() {
    return Collections.unmodifiableList(oMoves);
  }

  public Set<Integer> xSquares() {
    return Collections.unmodifiableSet(xs);
  }

  /** Squares with an X piece on top of one of the robot's Os. */
  public List<Integer> conflicts() {
    List<Integer> c = new ArrayList<>();
    for (int sq : oMoves) if (xs.contains(sq)) c.add(sq);
    Collections.sort(c);
    return c;
  }

  /** The board as the bot sees it. An X on an O square is left out (the O stays). */
  public Game game() {
    Game g = new Game();
    for (int sq : oMoves) g.set(sq, ROBOT);
    for (int sq : xs) if (g.isFree(sq)) g.set(sq, HUMAN);
    return g;
  }

  public State state() {
    if (!conflicts().isEmpty()) return State.CONFLICT;
    int x = xs.size(), o = oMoves.size();
    if (x < o) return State.X_MISSING;
    if (x > o + 1) return State.TOO_MANY_X;
    if (game().isOver()) return State.OVER;
    return x == o + 1 ? State.ROBOT_TURN : State.YOUR_TURN;
  }

  public String message() {
    int x = xs.size(), o = oMoves.size();
    switch (state()) {
      case CONFLICT:
        return "Square " + conflicts().get(0) + " has an X piece on the robot's O. Move that X.";
      case X_MISSING:
        return "An X piece is missing. Put it back, or press Reset board to start over.";
      case TOO_MANY_X:
        if (o == 0) return "Clear the board: take the X pieces off to start a new game.";
        int extra = x - o - 1;
        return "Too many Xs: place one X per turn (take " + extra + " off).";
      case OVER: {
        Game g = game();
        String end = g.winner() == HUMAN ? "You win!" : g.winner() == ROBOT ? "The robot wins." : "Draw.";
        return end + " Take the X pieces off and press Reset board.";
      }
      case ROBOT_TURN:
        return "Robot's turn.";
      default:
        return "Your turn: put an X piece on the board.";
    }
  }
}
