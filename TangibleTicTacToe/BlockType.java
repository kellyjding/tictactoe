/** The seven block types, plus UNKNOWN for fiducial IDs that blocks.json does not map. */
public enum BlockType {
  HAT("HAT", "on robot's turn"),
  WIN("WIN", "if robot can win on next turn, play winning square"),
  BLOCK("BLOCK", "if opponent can win on their next turn, play blocking square"),
  CENTER("CENTER", "if center is free, play center"),
  CORNER("CORNER", "if corner is free, play a random corner"),
  EDGE("EDGE", "if edge is free, play a random edge"),
  RANDOM("RANDOM", "play random square"),
  UNKNOWN("?", "unknown block");

  public final String shortName;
  public final String defaultLabel;

  BlockType(String shortName, String defaultLabel) {
    this.shortName = shortName;
    this.defaultLabel = defaultLabel;
  }
}
