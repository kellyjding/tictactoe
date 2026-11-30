import java.util.*;

/** Tic-Tac-Toe board. Squares 1-9, left to right, top to bottom. X moves first. */
public class Game {
  public static final char EMPTY = ' ';
  public static final int CENTER = 5;
  public static final int[] CORNERS = {1, 3, 7, 9};
  public static final int[] EDGES = {2, 4, 6, 8};
  public static final int[][] LINES = {
    {1, 2, 3}, {4, 5, 6}, {7, 8, 9},
    {1, 4, 7}, {2, 5, 8}, {3, 6, 9},
    {1, 5, 9}, {3, 5, 7}
  };

  private final char[] cells = new char[10];  // index 0 unused

  public Game() {
    reset();
  }

  /** e.g. "XX./O../O.." ('.' or space = empty, '/' and '|' are ignored). */
  public static Game fromString(String s) {
    Game g = new Game();
    int sq = 1;
    for (char c : s.toCharArray()) {
      if (c == '/' || c == '|') continue;
      if (sq > 9) throw new IllegalArgumentException("too many squares: " + s);
      char u = Character.toUpperCase(c);
      g.cells[sq++] = (u == 'X' || u == 'O') ? u : EMPTY;
    }
    if (sq != 10) throw new IllegalArgumentException("need 9 squares: " + s);
    return g;
  }

  public void reset() {
    Arrays.fill(cells, EMPTY);
  }

  public Game copy() {
    Game g = new Game();
    System.arraycopy(cells, 0, g.cells, 0, cells.length);
    return g;
  }

  private static void check(int sq) {
    if (sq < 1 || sq > 9) throw new IllegalArgumentException("square must be 1-9: " + sq);
  }

  public char get(int sq) {
    check(sq);
    return cells[sq];
  }

  public void set(int sq, char c) {
    check(sq);
    cells[sq] = c;
  }

  /** empty -> X -> O -> empty (for clicking squares by hand). */
  public void cycle(int sq) {
    char c = get(sq);
    set(sq, c == EMPTY ? 'X' : c == 'X' ? 'O' : EMPTY);
  }

  public boolean isFree(int sq) {
    return get(sq) == EMPTY;
  }

  public List<Integer> freeAmong(int... squares) {
    List<Integer> free = new ArrayList<>();
    for (int sq : squares) if (isFree(sq)) free.add(sq);
    return free;
  }

  public List<Integer> freeSquares() {
    return freeAmong(1, 2, 3, 4, 5, 6, 7, 8, 9);
  }

  public int count(char p) {
    int n = 0;
    for (int sq = 1; sq <= 9; sq++) if (cells[sq] == p) n++;
    return n;
  }

  /** The first completed line, or null. */
  public int[] winningLine() {
    for (int[] l : LINES) {
      char c = cells[l[0]];
      if (c != EMPTY && c == cells[l[1]] && c == cells[l[2]]) return l;
    }
    return null;
  }

  public char winner() {
    int[] l = winningLine();
    return l == null ? EMPTY : cells[l[0]];
  }

  public boolean isFull() {
    return freeSquares().isEmpty();
  }

  public boolean isOver() {
    return winner() != EMPTY || isFull();
  }

  /** Free squares where playing p would complete a line for p, ascending. */
  public List<Integer> winningMoves(char p) {
    List<Integer> moves = new ArrayList<>();
    for (int sq = 1; sq <= 9; sq++) {
      if (cells[sq] != EMPTY) continue;
      cells[sq] = p;
      boolean wins = winner() == p;
      cells[sq] = EMPTY;
      if (wins) moves.add(sq);
    }
    return moves;
  }

  public static char other(char p) {
    return p == 'X' ? 'O' : 'X';
  }

  /** Whose turn it is by piece count, assuming X moves first. */
  public char turnByCount() {
    return count('X') <= count('O') ? 'X' : 'O';
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    for (int sq = 1; sq <= 9; sq++) {
      sb.append(cells[sq] == EMPTY ? '.' : cells[sq]);
      if (sq == 3 || sq == 6) sb.append('/');
    }
    return sb.toString();
  }
}
