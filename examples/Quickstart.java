import com.littlevoicelabs.LittleVoice;
import com.littlevoicelabs.LittleVoiceException;
import com.littlevoicelabs.ScoreRequest;
import com.littlevoicelabs.ScoreResult;
import com.littlevoicelabs.ScoredWord;
import java.nio.file.Path;

/**
 * Scores one recording.
 *
 * <pre>
 * export LITTLEVOICE_API_KEY=lv_live_...      # or LITTLEVOICE_BASE_URL=http://127.0.0.1:8080 for a local server
 * ./gradlew quickstart --args="ship.wav ship"
 * </pre>
 */
public final class Quickstart {
    private Quickstart() {}

    /**
     * @param args the audio path, then the words the child was meant to say
     */
    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("usage: Quickstart <audio-file> <text>");
            System.exit(2);
        }
        String text = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        LittleVoice lv = LittleVoice.builder().build(); // reads LITTLEVOICE_API_KEY / LITTLEVOICE_BASE_URL
        try {
            ScoreResult result = lv.score(ScoreRequest.builder()
                    .audio(Path.of(args[0]))
                    .text(text)
                    .mode(ScoreRequest.MODE_GOP)
                    .build());
            System.out.println("expected " + result.expectedIpa() + "  heard " + result.heardIpa());
            System.out.println("phone error rate " + result.phoneErrorRate() + ", mean score " + result.meanScore());
            for (ScoredWord w : result.words()) {
                System.out.println("  " + w.word() + ": " + (w.correct() ? "correct" : "needs work")
                        + " score=" + w.score() + " sounds=" + w.phoneScores());
            }
            if (result.usage() != null) {
                System.out.println("minutes remaining: "
                        + (result.usage().minutesUnlimited() ? "unlimited" : result.usage().minutesRemaining()));
            }
            System.out.println("Scores support a teacher's judgment; they are not a diagnosis or placement decision.");
        } catch (LittleVoiceException e) {
            System.err.println("Little Voice error: " + e);
            System.exit(1);
        }
    }
}
