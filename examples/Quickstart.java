import com.littlevoicelabs.LittleVoice;
import com.littlevoicelabs.LittleVoiceException;
import com.littlevoicelabs.Samples;
import com.littlevoicelabs.ScoreRequest;
import com.littlevoicelabs.ScoreResult;
import com.littlevoicelabs.ScoredWord;

/**
 * Scores one recording: the bundled sample, or your own file or URL.
 *
 * <pre>
 * export LITTLEVOICE_API_KEY=lv_live_...      # or LITTLEVOICE_BASE_URL=http://127.0.0.1:8080 for a local server
 * ./gradlew quickstart                         # the bundled sample, "ship red"
 * ./gradlew quickstart --args="ship.wav ship"  # your own recording (a path or an http(s) URL)
 * </pre>
 */
public final class Quickstart {
    private Quickstart() {}

    /**
     * @param args nothing for the bundled sample, else the audio path or URL, then the words said
     */
    public static void main(String[] args) {
        if (args.length == 1) {
            System.err.println("usage: Quickstart [<audio-file-or-url> <text>]");
            System.exit(2);
        }
        LittleVoice lv = LittleVoice.builder().build(); // reads LITTLEVOICE_API_KEY / LITTLEVOICE_BASE_URL
        try {
            ScoreRequest.Builder request = ScoreRequest.builder().scores(true);
            if (args.length == 0) {
                Samples.WordSample sample = Samples.word();
                request.audio(sample.audio(), sample.filename()).text(sample.text());
            } else {
                request.audio(args[0]).text(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
            }
            ScoreResult result = lv.score(request.build());
            System.out.println("expected " + result.expectedIpa() + "  heard " + result.heardIpa());
            for (ScoredWord w : result.words()) {
                System.out.println("  " + w.word() + ": " + (w.correct() ? "correct" : "needs work")
                        + " score=" + w.score() + " sounds=" + w.phoneScores());
            }
            if (result.usage() != null) {
                System.out.println("minutes remaining: " + result.usage().minutesRemaining());
            }
            System.out.println("Scores support a teacher's judgment; they are not a diagnosis or placement decision.");
        } catch (LittleVoiceException e) {
            System.err.println("Little Voice error: " + e);
            System.exit(1);
        }
    }
}
