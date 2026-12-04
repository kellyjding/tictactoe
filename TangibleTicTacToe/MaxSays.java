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
      case RANDOM: return "Play a random square";
      default:     return t.toString();
    }
  }

  /** What Max says on its turn, before the move is locked in. */
  public static String plan(BotTrace t) {
    if (!t.moved()) return noMove(t);
    switch (t.firedType) {
      case WIN:    return "I'd win with square " + t.square + "!";
      case BLOCK:  return t.threats > 1 ? "You have two ways to win! I can only block one." : "I'd block you!";
      case CENTER: return "I'd take the center!";
      case CORNER: return "I'd play a random corner!";
      case EDGE:   return "I'd play a random edge!";
      case RANDOM: return "I'd play a random square!";
      default:     return "I'd play square " + t.square + ".";
    }
  }

  /** What Max says about the move it just made. */
  public static String played(BotTrace t) {
    switch (t.firedType) {
      case WIN:    return "Three in a row!";
      case BLOCK:  return t.threats > 1 ? "I blocked one of your two ways to win." : "I blocked you!";
      case CENTER: return "I took the center!";
      case CORNER: return "I played a random corner!";
      case EDGE:   return "I played a random edge!";
      case RANDOM: return "I played a random square!";
      default:     return "I played square " + t.square + ".";
    }
  }

  static String noMove(BotTrace t) {
    String s = t.summary;
    if (s.contains("no hat")) return "Put \"on Max's turn\" at the top so I know when to go.";
    if (s.contains("no blocks under it")) return "Give me some rules!";
    if (s.contains("no block applied")) return "I'm stuck! Try adding \"play random square\".";
    if (s.contains("game over")) return "The game is over.";
    return "I'm stuck!";
  }
}
