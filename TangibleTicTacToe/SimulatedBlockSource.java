import java.util.*;

/**
 * Stand-in for the camera: cards with positions in normalized camera coordinates.
 * Cards outside 0..1 (e.g. in the on-screen tray) are not "seen". Hidden cards and
 * occludeAll simulate dropouts (a hand over the blocks). Drawing lives in the sketch.
 */
public class SimulatedBlockSource implements BlockSource {

  public static class Card {
    public final int id;
    public final long sessionId;
    public float x, y, angle;
    public final float homeX, homeY;
    public boolean hidden;

    Card(int id, long sessionId, float homeX, float homeY) {
      this.id = id;
      this.sessionId = sessionId;
      this.homeX = homeX;
      this.homeY = homeY;
      this.x = homeX;
      this.y = homeY;
    }

    public boolean inView() {
      return x >= 0 && x <= 1 && y >= 0 && y <= 1;
    }
  }

  private final List<Card> cards = new ArrayList<>();  // last = drawn on top
  private long nextSession = 1;
  private boolean occludeAll = false;

  public synchronized Card addCard(int id, float homeX, float homeY) {
    Card c = new Card(id, nextSession++, homeX, homeY);
    cards.add(c);
    return c;
  }

  public synchronized List<Card> cards() {
    return new ArrayList<>(cards);
  }

  /** Topmost card whose rectangle (center +- half size) contains the point, or null. */
  public synchronized Card cardAt(float x, float y, float halfW, float halfH) {
    for (int i = cards.size() - 1; i >= 0; i--) {
      Card c = cards.get(i);
      if (Math.abs(x - c.x) <= halfW && Math.abs(y - c.y) <= halfH) return c;
    }
    return null;
  }

  public synchronized void bringToFront(Card c) {
    if (cards.remove(c)) cards.add(c);
  }

  public synchronized void moveCard(Card c, float x, float y) {
    c.x = x;
    c.y = y;
  }

  public synchronized void sendHome(Card c) {
    c.x = c.homeX;
    c.y = c.homeY;
    c.hidden = false;
  }

  public synchronized void sendAllHome() {
    for (Card c : cards) sendHome(c);
  }

  public synchronized void setOccludeAll(boolean on) {
    occludeAll = on;
  }

  @Override
  public synchronized List<Marker> snapshot(long nowMs) {
    List<Marker> out = new ArrayList<>();
    if (occludeAll) return out;
    for (Card c : cards) {
      if (!c.hidden && c.inView()) out.add(new Marker(c.id, c.sessionId, c.x, c.y, c.angle, nowMs));
    }
    return out;
  }

  @Override
  public String name() {
    return "simulated";
  }
}
