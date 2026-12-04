import java.util.*;

/**
 * Turns the bot's decision into what Max says on screen: short, first person, no jargon.
 * Plain Java so the tests can check it.
 */
public class MaxSays {

  /** The question each rule block asks, for the "how I decided" checklist. */
  public static String question(BlockType t) {
    switch (t) {
      case WIN:    return "Can I win right now?";
      case BLOCK:  return "Can you win next turn?";
      case CENTER: return "Is the center free?";
      case CORNER: return "Is a corner free?";
      case EDGE:   return "Is an edge free?";
      case RANDOM: return "Pick any empty square";
      default:     return t.toString();
    }
  }

  /** Why Max picked its square, e.g. "it stops you from getting three in a row". */
  public static String because(BotTrace t, boolean past) {
    if (t.firedType == null) return "";
    switch (t.firedType) {
      case WIN:
        return "it gets me three in a row!";
      case BLOCK:
        if (t.threats > 1) return "you had two ways to win, and I " + (past ? "could" : "can") + " only block one.";
        return "it stops you from getting three in a row.";
      case CENTER:
        return "the center " + (past ? "was" : "is") + " free.";
      case CORNER:
        return "a corner " + (past ? "was" : "is") + " free, so I picked one.";
      case EDGE:
        return "an edge " + (past ? "was" : "is") + " free, so I picked one.";
      case RANDOM:
        return t.checked.size() > 1
            ? "none of my other rules worked, so I picked any empty square."
            : "I just pick any empty square.";
      default:
        return "";
    }
  }

  /** What Max says on its turn, before the move is locked in. */
  public static String plan(BotTrace t) {
    if (t.moved()) return "I'd play square " + t.square + " because " + because(t, false);
    return noMove(t);
  }

  /** What Max says about the move it just made. */
  public static String played(BotTrace t) {
    return "I played square " + t.square + " because " + because(t, true);
  }

  static String noMove(BotTrace t) {
    String s = t.summary;
    if (s.contains("no hat")) return "I don't know when it's my turn. Put the \"on Max's turn\" block at the top.";
    if (s.contains("no blocks under it")) return "Give me some rules! Put blocks under \"on Max's turn\".";
    if (s.contains("no block applied")) return "None of my rules work here, so I'm stuck. Add \"play random square\" at the bottom.";
    if (s.contains("game over")) return "The game is over.";
    return "I'm stuck.";
  }
}
