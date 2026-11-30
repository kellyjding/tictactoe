import java.util.List;

/** Anything that can report which markers are visible right now (camera or simulation). */
public interface BlockSource {
  /** Markers currently visible. Called once per sketch frame. */
  List<Marker> snapshot(long nowMs);

  /** Short name shown in the UI, e.g. "simulated" or "reacTIVision". */
  String name();
}
