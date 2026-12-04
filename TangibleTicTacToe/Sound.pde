// Max's voice and the game's sound effects. No libraries: the voice is macOS's built-in
// "say" command, and the effects are tones made with Java's own javax.sound.
// The voice name is "maxVoice" in data/settings.json ("" = the system voice).
// If speech or audio isn't available, the game just stays quiet.

import javax.sound.sampled.*;

boolean soundOn = true;
String maxVoice = "Junior";
final int SPEAK_AFTER_MS = 900;  // Max waits until its line has settled (you may still be moving your X)

String heardText = "", spokenText = "";
int heardAt = 0;
Process sayProcess = null;

/** Called every frame with what Max's bubble says; speaks it once it has stayed the same for a moment. */
void maxHears(String text) {
  int now = millis();
  if (!text.equals(heardText)) {
    heardText = text;
    heardAt = now;
  }
  if (soundOn && !heardText.equals(spokenText) && now - heardAt >= SPEAK_AFTER_MS) {
    spokenText = heardText;
    speak(heardText);
  }
}

void speak(String text) {
  stopSpeaking();
  String clean = text.replace("→", "").replace("\"", "");
  try {
    ArrayList<String> cmd = new ArrayList<String>();
    cmd.add("say");
    if (maxVoice != null && !maxVoice.isEmpty()) { cmd.add("-v"); cmd.add(maxVoice); }
    cmd.add(clean);
    sayProcess = new ProcessBuilder(cmd).redirectErrorStream(true).start();
  } catch (Exception e) {
    sayProcess = null;  // no "say" on this computer: stay quiet
  }
}

void stopSpeaking() {
  if (sayProcess != null) sayProcess.destroy();
  sayProcess = null;
}

void toggleSound() {
  soundOn = !soundOn;
  if (!soundOn) stopSpeaking();
  else spokenText = "";  // say the current line again
}

// ---------------------------------------------------------------- effects

// Each effect is a list of {frequency Hz, length ms}; 0 Hz is a rest.
final float[][] SND_PLACE   = {{523, 70}, {784, 110}};
final float[][] SND_PLAN    = {{880, 40}};
final float[][] SND_OOPS    = {{220, 140}, {0, 40}, {196, 200}};
final float[][] SND_MAX_WIN = {{523, 110}, {659, 110}, {784, 110}, {1047, 260}};
final float[][] SND_YOU_WIN = {{392, 160}, {370, 160}, {349, 160}, {330, 380}};
final float[][] SND_DRAW    = {{523, 140}, {0, 30}, {523, 220}};

Match.State lastSoundState = null;
int lastSoundPlan = -1;

/** Plays effects when the game changes: Max's plan moves, the board goes wrong, the game ends. */
void updateSounds() {
  Match.State st = match.state();
  if (st != lastSoundState) {
    boolean bad = st == Match.State.TOO_MANY_X || st == Match.State.X_MISSING || st == Match.State.CONFLICT;
    if (bad) playTones(SND_OOPS);
    else if (st == Match.State.OVER) {
      char w = game.winner();
      playTones(w == ROBOT ? SND_MAX_WIN : w == HUMAN ? SND_YOU_WIN : SND_DRAW);
    }
    lastSoundState = st;
  }
  int plan = previewSquare();
  if (plan != lastSoundPlan) {
    if (plan > 0) playTones(SND_PLAN);
    lastSoundPlan = plan;
  }
}

/** Synthesizes and plays the tones on a background thread so drawing never waits. */
void playTones(final float[][] tones) {
  if (!soundOn) return;
  new Thread(new Runnable() {
    public void run() {
      try {
        float rate = 44100;
        int total = 0;
        for (float[] t : tones) total += (int) (rate * t[1] / 1000);
        byte[] buf = new byte[total * 2];
        int i = 0;
        for (float[] t : tones) {
          int n = (int) (rate * t[1] / 1000);
          for (int k = 0; k < n; k++, i++) {
            float env = min(1, min(k / 220.0, (n - k) / 660.0));  // soft attack and release, no clicks
            double ph = 2 * Math.PI * t[0] * k / rate;
            // a square-ish tone (a few odd harmonics) sounds a bit like a robot
            double v = t[0] == 0 ? 0 : (Math.sin(ph) + Math.sin(3 * ph) / 4 + Math.sin(5 * ph) / 9) * 0.22 * env;
            short s = (short) (v * 32767);
            buf[2 * i] = (byte) (s & 0xff);
            buf[2 * i + 1] = (byte) (s >> 8);
          }
        }
        AudioFormat fmt = new AudioFormat(rate, 16, 1, true, false);
        SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
        line.open(fmt);
        line.start();
        line.write(buf, 0, buf.length);
        line.drain();
        line.close();
      } catch (Exception e) {
        // no audio device: stay quiet
      }
    }
  }).start();
}

// ---------------------------------------------------------------- mute button

final int SND_W = 58, SND_X = RESET_X - SND_W - 8, SND_Y = RESET_Y;

boolean overSound() { return over(SND_X, SND_Y, SND_W, BTN_H); }

void drawSoundButton() {
  drawButton(SND_X, SND_Y, SND_W, soundOn ? "Mute" : "Unmute", overSound());
}
