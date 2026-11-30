import java.util.*;

/**
 * Maps fiducial IDs to block types (several IDs may share one type) and holds the labels.
 * The sketch fills it from data/blocks.json; tests use defaults().
 */
public class BlockCatalog {
  private final Map<Integer, BlockType> byId = new HashMap<>();
  private final Map<BlockType, String> labels = new EnumMap<>(BlockType.class);
  private final List<String> errors = new ArrayList<>();

  public BlockCatalog() {
    for (BlockType t : BlockType.values()) labels.put(t, t.defaultLabel);
  }

  /** IDs 0-6 for the seven blocks, 10-16 for printed duplicates (matches data/blocks.json). */
  public static BlockCatalog defaults() {
    BlockCatalog c = new BlockCatalog();
    BlockType[] order = {BlockType.HAT, BlockType.WIN, BlockType.BLOCK, BlockType.CENTER,
                         BlockType.CORNER, BlockType.EDGE, BlockType.RANDOM};
    for (int i = 0; i < order.length; i++) {
      c.assign(i, order[i]);
      c.assign(i + 10, order[i]);
    }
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
    BlockType prev = byId.get(id);
    if (prev != null && prev != type) {
      errors.add("id " + id + " is assigned to both " + prev + " and " + type + " (keeping " + prev + ")");
      return;
    }
    byId.put(id, type);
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
    return byId.containsKey(id);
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
