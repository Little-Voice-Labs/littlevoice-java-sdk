# Little Voice Java SDK

Java client for the [Little Voice](https://littlevoicelabs.com) API, which scores children's speech.
Send a recording, get JSON back as typed Java records.

- Java 17+
- One dependency: Jackson databind
- Uses `java.net.http.HttpClient`; thread-safe, reuse one client

> **Scores support a teacher's judgment; they are not a diagnosis or placement decision.**
> Keep this sentence in any UI that shows Little Voice scores.

## Install

Gradle (Kotlin DSL):

```kotlin
implementation("com.littlevoicelabs:littlevoice:0.1.0")
```

Maven:

```xml
<dependency>
  <groupId>com.littlevoicelabs</groupId>
  <artifactId>littlevoice</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Quickstart: score a word

```java
import com.littlevoicelabs.*;
import java.nio.file.Path;

LittleVoice lv = LittleVoice.builder().apiKey(System.getenv("LITTLEVOICE_API_KEY")).build();

ScoreResult result = lv.score(ScoreRequest.builder()
        .audio(Path.of("ship.wav"))
        .text("ship")
        .mode("gop")              // optional: "match" (default) or "gop"
        .build());

System.out.println(result.heardIpa() + " (PER " + result.phoneErrorRate() + ")");
ScoredWord word = result.words().get(0);
System.out.println(word.word() + " correct=" + word.correct() + " score=" + word.score());
System.out.println(word.phoneScores().get(0));   // PhoneScore[phone=ʃ, score=31] (gop mode only)
```

`mode("match")` (the default) counts sound errors per word against `tolerance`.
`mode("gop")` also returns a 0-100 goodness-of-pronunciation `score`, `soundedLike` and
`phoneScores()` per word, plus `meanScore()`; a word scoring at least `gopThreshold` (default 50)
is correct. There is no `phones` array; per-sound scores are in `phoneScores()`.

Give `text`, `expectedIpa`, or both (the IPA wins). Building a `ScoreRequest` with neither throws
`IllegalArgumentException` before any request is sent.

A runnable version is in [`examples/Quickstart.java`](examples/Quickstart.java):

```sh
export LITTLEVOICE_API_KEY=lv_live_...
./gradlew quickstart --args="ship.wav ship"
```

## Read a passage

```java
ReadResult reading = lv.read(ReadRequest.builder()
        .audio(Path.of("reading.webm"))
        .passage("Sam has a big brown dog. The dog likes to run in the park.")
        .build());

System.out.println(reading.wordsCorrectPerMinute() + " WCPM, accuracy " + reading.accuracy());
for (ReadWord w : reading.words()) {
    if (!"correct".equals(w.result())) {
        System.out.println(w.index() + " " + w.word() + ": " + w.result() + " said=" + w.said());
    }
}
```

`result` is one of `correct`, `substitution`, `omission`, `self_correction`, `not_reached`,
`possible_misread`. Enum-like fields are plain strings so a new server value never breaks parsing.
`misreadThreshold(x)` (0 < x <= 100) sets the score below which a "correct" word is flagged
`possible_misread`.

## Explain your thinking

`explain` takes a recording of a child explaining their thinking (up to 2 minutes) and returns their
exact words with timings, pauses, fillers, self-corrections, key terms and word confidence. These
are features, not scores.

```java
ExplainResult explanation = lv.explain(ExplainRequest.builder()
    .audio(Path.of("explanation.webm"))
    .prompt("How did you solve 23 + 18?")
    .keyTerms(List.of("tens", "regroup", "because"))
    .build());
System.out.println(explanation.keyTerms());

for (KeyTerm t : explanation.keyTerms()) {
    System.out.println(t.term() + ": " + (t.said() ? "said " + t.count() + "x at " + t.times() : "not said"));
}
System.out.println(explanation.timing().wordsPerMinute() + " words a minute, "
        + explanation.timing().pauses().size() + " pauses, " + explanation.fillers().count() + " fillers");
for (SelfCorrection c : explanation.selfCorrections()) {
    System.out.println(c.type() + ": \"" + c.said() + "\"");   // "repeat" or "restart"
}
```

Only the audio is required; `lv.explain(path)` also takes a `Path`, `byte[]` or `InputStream`
directly. Optional builder fields are sent only when set:

| Builder option | Sent as | Notes |
|---|---|---|
| `prompt(String)` | `prompt` | The question asked, at most 2000 characters. Returned as `prompt()`; never used for transcription. |
| `keyTerms(List<String>)` / `keyTerms(String...)` | one `key_terms` field holding a JSON list (a term may contain a comma) | At most 50 terms, each at most 6 words / 60 characters. `keyTerms()` in the result keeps this order. |
| `pauseThresholdMs(int)` | `pause_threshold_ms` | 200 to 5000; the server default is 700. |
| `countLikeAsFiller(boolean)` | `count_like_as_filler` (`true`/`false`) | Count "like" as a filler; the server default is false. |

`words()` holds every word, fillers included, as `ExplainWord` (`start`, `end` and `confidence` are
null when unavailable; `filler()`, `fillerBefore()` and `timingEstimated()` are false when the server
leaves them out). Times are seconds from the start of the audio; `Pause.afterWord()`,
`Pause.beforeWord()`, `InferredFiller.beforeWord()`, `LowConfidenceWord.index()` and
`SelfCorrection.words()` (first and last) are indexes into `words()`. `timing()` has `speechS`,
`wordsPerMinute` (non-filler words; null with no speech), `pauses` and `longestPauseS`; `fillers()`
has `count`, `words`, `inferred` and `approximate`; `lowConfidenceWords()` lists words the model was
unsure of. Errors are the same as for `read`, including the Free tier `daily_passage_limit`.

## Other methods

```java
PhonemesResult heard = lv.phonemes(Path.of("ship.wav"));        // IPA heard, with symbol timings
TranscribeResult text = lv.transcribe(Path.of("reading.webm"));  // word transcript, up to 60 s
G2PResult ipa = lv.g2p("ship red");                              // expected IPA for text
Health health = lv.health();                                     // returned for 200 and 503
```

Audio can be a `Path`, a `byte[]` or an `InputStream` (read fully; you close it), with an optional
filename to name the upload. Without one, a `Path` is named after its file and anything else is sent as
`"audio"`. Only the last part of a name is sent, never its directories, and you shouldn't put student
names or IDs in it. The server sniffs the format (WAV, FLAC, MP3, M4A, OGG, WebM):

```java
ScoreRequest.builder().audio(bytes, "ship.wav").text("ship").build();
PhonemesRequest.builder().audio(inputStream).filename("clip.webm").build();
```

`phonemes`, `transcribe` and `explain` also take a `Path`, `byte[]` or `InputStream` directly.

Every result record has camelCase accessors, boxed types (`Integer`, `Double`, `Boolean`) for
fields that may be absent, empty lists/maps instead of null, and `raw()` returning the full
response as a Jackson `JsonNode` (handy for fields newer than this SDK). Unknown fields are ignored.

`health()` returns the body on HTTP 503 as well: `status()` is `"loading"` while the model loads,
or `"error"`.

### Usage

Keyed responses carry a `usage()` block (null on a keyless local server):

```java
Usage u = result.usage();
System.out.println(u.minutesRemaining() + " minutes left");   // always a number: every plan is prepaid
if (u.nextExpiry() != null) {                                  // any tier, when some minutes expire
    System.out.println("next minutes expire " + u.nextExpiry());
}
```

`minutesUsedPeriod()` is `"lifetime"` on Free and `"calendar_month"` on Pay as you go and Custom.
`rateUsdPerMinute()` is the rate actually paid for the call and can be a blended value such as
`0.04333`.

## Configuration

| Builder option | Default | Notes |
|---|---|---|
| `apiKey(String)` | env `LITTLEVOICE_API_KEY` | Sent as `Authorization: Bearer <key>`. Null/blank sends no key. |
| `baseUrl(String)` | env `LITTLEVOICE_BASE_URL`, else `https://api.littlevoicelabs.com` | Trailing `/` removed. |
| `timeout(Duration)` | 300 s | Per attempt (a 3-minute reading plus a GPU cold start). |
| `maxRetries(int)` | 2 | Retries after the first attempt (up to 3 attempts). |
| `httpClient(HttpClient)` | a new client | For proxies, custom TLS, or tests. |

Every request sends `Accept: application/json` and `User-Agent: littlevoice-java/0.1.0`.

### Local server

A local server runs without keys:

```java
LittleVoice lv = LittleVoice.builder().baseUrl("http://127.0.0.1:8080").apiKey(null).build();
```

## Errors and retries

All exceptions are unchecked. Argument problems throw `IllegalArgumentException`; everything else
extends `LittleVoiceException`:

```
LittleVoiceException
├── ApiConnectionException          network failure, no HTTP response
│   └── ApiTimeoutException         an attempt exceeded the timeout
└── ApiException                    any non-2xx: getStatus(), getCode(), getMessage(), getDocsUrl(),
    │                               getBuyUrl(), getRetryAfter() (seconds), getUsage(), getBody(), getBodyJson()
    ├── AuthenticationException     401
    ├── InsufficientMinutesException 402 (getBuyUrl())
    ├── PermissionDeniedException   403
    └── RateLimitException          429 (getCode(): rate_limited / too_many_concurrent / daily_passage_limit)
```

(The other SDKs call these `LittleVoiceError`, `APIError`, ... The Java SDK uses Java naming;
the hierarchy and codes are the same.)

**429 and 402 are different things:**

- **429 `RateLimitException`** means *slow down*. `rate_limited` (requests per minute) and
  `too_many_concurrent` are retried automatically, honouring `Retry-After` (capped at 60 s).
  `daily_passage_limit` (Free tier passage reads) is **not** retried: it resets at midnight UTC.
- **402 `InsufficientMinutesException`** means *out of prepaid minutes*. It is never retried;
  send the user to `getBuyUrl()`.

The SDK retries (up to `maxRetries`) connection errors, timeouts, HTTP 408, 502, 503, 504 and the
two retryable 429 codes. It never retries 402, `daily_passage_limit`, other 4xx, or 500. Without a
`Retry-After` header the delay is `min(0.5 * 2^attempt, 8)` seconds with ±25% jitter. Failed calls
are never billed, so retries are safe. A body without an `error` object (say, a proxy's HTML 502)
gives code `http_error` and message `HTTP <status>: <first 200 chars>`.

```java
try {
    lv.read(request);
} catch (InsufficientMinutesException e) {
    System.err.println("Out of minutes. Buy more at " + e.getBuyUrl());
} catch (RateLimitException e) {
    if (ErrorCodes.DAILY_PASSAGE_LIMIT.equals(e.getCode())) {
        System.err.println("Daily passage limit reached; try again tomorrow.");
    } else {
        System.err.println(e.getCode() + ": try again in " + e.getRetryAfter() + " s");
    }
} catch (ApiException e) {
    System.err.println(e.getStatus() + " " + e.getCode() + ": " + e.getMessage());
}
```

## Named values

Fields with a fixed set of values are plain strings, so a value a newer server adds never breaks
parsing. Compare them with these constants (and treat anything else as unknown):

| Class | Values of |
|---|---|
| `ScoreModes` | `ScoreRequest.Builder.mode(...)` and `ScoreResult.mode()`: `MATCH`, `GOP` |
| `ReadWordResults` | `ReadWord.result()`: `CORRECT`, `SUBSTITUTION`, `OMISSION`, `SELF_CORRECTION`, `NOT_REACHED`, `POSSIBLE_MISREAD` |
| `InsertionTypes` | `Insertion.type()`: `INSERTION`, `REPETITION` |
| `ReadFlags` | `ReadResult.flags()`, e.g. `NOISY_AUDIO`, `POSSIBLE_MISREAD`, `NO_TIMING` |
| `SelfCorrectionTypes` | `SelfCorrection.type()`: `REPEAT`, `RESTART` |
| `ExplainFlags` | `ExplainResult.flags()`: `NOISY_AUDIO`, `FORCED_CHUNK_CUT`, `NO_WORDS_RECOGNISED`, `CONFIDENCE_UNAVAILABLE` |
| `PhoneErrorTypes` | `PhoneError.type()`: `SUBSTITUTION`, `DELETION`, `INSERTION` |
| `AlignmentOpTypes` | `AlignmentOp.type()`: `MATCH` plus the three above |
| `HealthStatuses`, `WordServiceStatuses` | `Health.status()` and `Health.wordService()` |
| `ErrorCodes` | `ApiException.getCode()`, e.g. `NO_SPEECH`, `AUDIO_TOO_LONG`, `WORD_SERVICE_UNAVAILABLE` |

They are compile-time constants, so they work as `switch` labels:

```java
ReadResult reading = lv.read(request);
for (ReadWord w : reading.words()) {
    switch (w.result()) {
        case ReadWordResults.CORRECT, ReadWordResults.SELF_CORRECTION -> { }
        case ReadWordResults.OMISSION -> System.out.println(w.word() + ": skipped");
        default -> System.out.println(w.word() + ": " + w.result());
    }
}
if (reading.flags().contains(ReadFlags.NOISY_AUDIO)) {
    System.out.println("The recording was noisy: check the result by ear.");
}
```

## Building

```sh
./gradlew build        # compile, unit tests, javadoc
```

No local JDK? Use Docker:

```sh
docker run --rm -u $(id -u):$(id -g) -e GRADLE_USER_HOME=/work/.gradle-home \
  -v "$PWD":/work -w /work gradle:8.10-jdk17 gradle build --no-daemon
```

Unit tests run against an in-process fake server. Live smoke tests run only when
`LITTLEVOICE_LIVE_BASE_URL` is set (clips default to `../littlevoice/...`; override with
`LITTLEVOICE_LIVE_CLIP` and `LITTLEVOICE_LIVE_READ_CLIP`); the read, transcribe and explain live
tests also need `LITTLEVOICE_LIVE_READ=1`.

## License

TODO: the license has not been chosen yet.
