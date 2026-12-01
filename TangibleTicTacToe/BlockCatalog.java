import java.util.*;

/**
 * Maps fiducial IDs to block types (several IDs may share one type) and holds the labels.
 * The sketch fills it from data/blocks.json; tests use defaults().
 */
public class BlockCatalog {
  private final Map<Integer, BlockType> byId = new HashMap<>();
  private final Map<BlockType, String> labels = new EnumMap<>(BlockType.class);
  private final Set<Integer> xPieces = new TreeSet<>();
  private final List<String> errors = new ArrayList<>();

  public BlockCatalog() {
    for (BlockType t : BlockType.values()) labels.put(t, t.defaultLabel);
  }

  /** X pieces 0-4, blocks 5-11 (matches data/blocks.json). */
  public static BlockCatalog defaults() {
    BlockCatalog c = new BlockCatalog();
    BlockType[] order = {BlockType.HAT, BlockType.WIN, BlockType.BLOCK, BlockType.CENTER,
                         BlockType.CORNER, BlockType.EDGE, BlockType.RANDOM};
    for (int i = 0; i < order.length; i++) c.assign(i + 5, order[i]);
    for (int i = 0; i <= 4; i++) c.assignXPiece(i);
    return c;
  }

  /** Block type from its blocks.json name (case-insensitive), or null if there is no such type. */
  public static BlockType parseType(String name) {
    try {
      return BlockType.valueOf(name.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  public void assign(int id, BlockType type) {
    if (xPieces.contains(id)) {
      errors.add("id " + id + " is both an X piece and a " + type + " block (keeping X piece)");
      return;
    }
    BlockType prev = byId.get(id);
    if (prev != null && prev != type) {
      errors.add("id " + id + " is assigned to both " + prev + " and " + type + " (keeping " + prev + ")");
      return;
    }
    byId.put(id, type);
  }

  /** Marks an ID as an X game piece (read from the board, never part of a program). */
  public void assignXPiece(int id) {
    if (byId.containsKey(id)) {
      errors.add("id " + id + " is both a " + byId.get(id) + " block and an X piece (keeping the block)");
      return;
    }
    xPieces.add(id);
  }

  public boolean isXPiece(int id) {
    return xPieces.contains(id);
  }

  public List<Integer> xPieceIds() {
    return new ArrayList<>(xPieces);
  }

  public void setLabel(BlockType type, String label) {
    labels.put(type, label);
  }

  public BlockType typeOf(int id) {
    BlockType t = byId.get(id);
    return t == null ? BlockType.UNKNOWN : t;
  }

  public String label(BlockType type) {
    return labels.get(type);
  }

  public String labelFor(int id) {
    if (xPieces.contains(id)) return "X piece (id " + id + ")";
    BlockType t = typeOf(id);
    return t == BlockType.UNKNOWN ? "unknown block (id " + id + ")" : labels.get(t);
  }

  public List<Integer> idsFor(BlockType type) {
    List<Integer> ids = new ArrayList<>();
    for (Map.Entry<Integer, BlockType> e : byId.entrySet()) if (e.getValue() == type) ids.add(e.getKey());
    Collections.sort(ids);
    return ids;
  }

  public boolean isKnown(int id) {
    return byId.containsKey(id) || xPieces.contains(id);
  }

  /** Problems found while building the catalog (conflicting IDs, block types with no ID). */
  public List<String> errors() {
    List<String> all = new ArrayList<>(errors);
    for (BlockType t : BlockType.values()) {
      if (t != BlockType.UNKNOWN && idsFor(t).isEmpty()) all.add("no fiducial ID assigned to " + t);
    }
    return all;
  }
}
