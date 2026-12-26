# Little Voice Java SDK

Score children's speech from Java: send a recording, get typed results back from the
[Little Voice](https://littlevoicelabs.com) API.

## Install

Coming to Maven Central as `com.littlevoicelabs:littlevoice`. Until then, build it from source
into your local Maven repository:

```sh
git clone https://github.com/Little-Voice-Labs/littlevoice-java-sdk
cd littlevoice-java-sdk && ./gradlew publishToMavenLocal
```

then add `mavenLocal()` to your repositories and:

```kotlin
implementation("com.littlevoicelabs:littlevoice:0.1.0")   // Gradle (Maven below)
```

Java 17+. Keep your API key on your server, never in an app or browser.

## Get an API key

1. Sign up at **[littlevoicelabs.com/signup](https://littlevoicelabs.com/signup)** with your work
   email (personal addresses like Gmail aren't accepted). We email you a 6-digit code to confirm it.
2. Your account starts with **30 free minutes** of audio, every endpoint included.
3. On your [dashboard](https://littlevoicelabs.com/dashboard), under **API keys**, name a key and
   click **Create key**. Copy it straight away: it's shown only once.
4. Put it in your server's environment:

   ```bash
   export LITTLEVOICE_API_KEY=lv_live_...
   ```

Already have an account? [Sign in](https://littlevoicelabs.com/signin). Pricing is at
[littlevoicelabs.com/pricing](https://littlevoicelabs.com/pricing). If a call is made without a
key, the error message says where to get one.

## Quickstart

```java
import com.littlevoicelabs.*;

LittleVoice lv = LittleVoice.builder().build();                     // key from LITTLEVOICE_API_KEY
ScoreResult result = lv.score(Samples.word().audio(), Samples.word().text());   // bundled "ship red"
for (ScoredWord w : result.words()) {
    System.out.println(w.word() + ": " + (w.correct() ? "correct" : "needs work"));
}
```

Your own recording: `lv.score("ship.wav", "ship")` (a file path, an `https://` URL or `byte[]`).

## What you can call

```java
// Score words, with a 0-100 score per word and per sound
lv.score(ScoreRequest.builder().audio("ship.wav").text("ship").scores(true).build());
//   words(): word, correct, score, phoneScores, soundedLike, errors; meanScore()

// Read a passage
lv.read(Samples.reading().audio(), Samples.reading().passage());
//   passage(), accuracy(), wordsCorrectPerMinute(), words(): result "substitution", said "hat" for "mat"

// Explain your thinking: the child's words and features, not scores
lv.explain(ExplainRequest.builder().audio("explanation.webm")
        .prompt("How did you solve 23 + 18?").keyTerms("tens", "regroup", "because").build());
//   transcript(), keyTerms(): term, said, count, times; timing(), fillers(), selfCorrections()

lv.phonemes("ship.wav");     // heardIpa(), symbols() with timings
lv.transcribe("read.webm");  // text(), chunks()
lv.g2p("ship red");          // expectedIpa() for text, no audio

// Buy minutes
lv.pricing();                                      // packs(), freeMinutes(); no key needed
lv.checkout(CheckoutRequest.pack("starter"));      // checkoutUrl(): open it in a browser to pay
```

> **Scores support a teacher's judgment; they are not a diagnosis or placement decision.**
> Keep this sentence in any UI that shows Little Voice scores.

Try it from this repo: `./gradlew quickstart` scores the bundled sample;
`./gradlew quickstart --args="ship.wav ship"` scores yours ([`examples/Quickstart.java`](examples/Quickstart.java)).

---

## Reference

- [Install with Maven](#install-with-maven)
- [Audio inputs](#audio-inputs)
- [Bundled samples](#bundled-samples)
- [score](#score) · [read](#read) · [explain](#explain) · [phonemes, transcribe, g2p, health, warmup](#phonemes-transcribe-g2p-health-warmup)
- [Buying minutes: pricing, offers, purchases, checkout](#buying-minutes-pricing-offers-purchases-checkout)
- [Results](#results) · [Usage](#usage)
- [Configuration](#configuration) · [Local server](#local-server)
- [Errors and retries](#errors-and-retries)
- [Named values](#named-values)
- [Building and testing](#building-and-testing)

### Install with Maven

```xml
<dependency>
  <groupId>com.littlevoicelabs</groupId>
  <artifactId>littlevoice</artifactId>
  <version>0.1.0</version>
</dependency>
```

One dependency (Jackson databind). Uses `java.net.http.HttpClient`; clients are thread-safe, so
reuse one.

### Audio inputs

Every audio method takes audio as:

| Form | One-line call | Request builder | Upload filename |
|---|---|---|---|
| File path | `lv.score("ship.wav", text)`, `lv.score(Path.of(...), text)` | `.audio("ship.wav")`, `.audio(Path)` | the file's name |
| http(s) URL | `lv.score("https://.../ship.wav", text)` | `.audio("https://...")`, `.audio(URI)` | the URL's last path segment, else `audio` |
| Bytes | `lv.score(bytes, text)` | `.audio(bytes)`, `.audio(bytes, "ship.wav")` | `audio` |
| Stream | `lv.phonemes(stream)` (also `transcribe`, `explain`) | `.audio(stream)`, `.audio(stream, "clip.webm")` | `audio` |

A `String` is a URL when it starts with `http://` or `https://` (any case), otherwise a path.
`.filename(...)` always wins. Only the last part of a name is sent, never its directories; don't
put student names or IDs in file names. The server sniffs the format (WAV, FLAC, MP3, M4A, OGG,
WebM). Streams are read fully when the request is built; you close them.

A URL is downloaded once, just before the API request (so retries resend the same bytes), using
the client's `HttpClient` and timeout, with no retries, following redirects. Your API key and the
SDK's headers are never sent to the URL's host. A non-2xx answer or a body over 50 MB throws
`LittleVoiceException` (`Could not download audio from https://host/path: HTTP 404`); a network
failure throws `ApiConnectionException`. Neither is billed.

One-line calls: `score(audio, text)`, `read(audio, passage)`, and `explain`, `phonemes`,
`transcribe` with just the audio, where audio is a `String`, `Path` or `byte[]` (plus
`InputStream` for the last three). Everything else goes through the request builders.

### Bundled samples

`Samples.word()` (`audio`, `filename`, `text` = "ship red"), `Samples.reading()` (`audio`,
`filename`, `passage`; the clip says "hat" for "mat") and `Samples.explanation()` (`audio`,
`filename`, `prompt`, `keyTerms`) are Ogg Opus clips inside the jar. `audio()` is a fresh
`byte[]` each call.

Synthetic adult speech (Piper, public-domain LJSpeech voice), for trying the API; not children's
speech.

### score

`POST /v1/score`. Give `text`, `expectedIpa`, or both (the IPA wins); neither throws
`IllegalArgumentException` before any request.

| Builder option | Default | |
|---|---|---|
| `scores(boolean)` | off | Add a 0-100 `score` per word, `phoneScores()` per sound, `soundedLike` and `meanScore()`. |
| `passScore(double)` | 50 | With scores: a word scoring at least this is correct (0 < x ≤ 100). Turns scores on; with `scores(false)` it's an error. |
| `allowedErrors(int)` | 0 | Without scores: sound errors allowed per word before it's marked wrong. |
| `expectedIpa(String)` | | Expected IPA; overrides the text lookup. |

Older names still work: `mode("gop"/"match")` (= `scores(true/false)`, constants in `ScoreModes`),
`gopThreshold` (= `passScore`) and `tolerance` (= `allowedErrors`). Giving a new name and its old
name with different values throws `IllegalArgumentException`. `result.mode()` still says `"gop"` or
`"match"`. There is no `phones` array; per-sound scores are in `phoneScores()`.

### read

`POST /v1/read`, a recording up to 2 minutes. `passage` is required. `misreadThreshold(x)`
(0 < x ≤ 100) sets the score below which a "correct" word is flagged `possible_misread`.
`ReadWord.result()` is one of `correct`, `substitution`, `omission`, `self_correction`,
`not_reached`, `possible_misread`; `insertions()` lists insertions and repetitions.

### explain

`POST /v1/explain`, a child explaining their thinking (up to 2 minutes). Returns their exact words
with timings, pauses, fillers, self-corrections, key terms and word confidence: features, not
scores. Only the audio is required; options are sent only when set:

| Builder option | Sent as | Notes |
|---|---|---|
| `prompt(String)` | `prompt` | The question asked, at most 2000 characters. Returned as `prompt()`; never used for transcription. |
| `keyTerms(List<String>)` / `keyTerms(String...)` | one `key_terms` field holding a JSON list (a term may contain a comma) | At most 50 terms, each at most 6 words / 60 characters. `keyTerms()` in the result keeps this order. |
| `pauseThresholdMs(int)` | `pause_threshold_ms` | 200 to 5000; the server default is 700. |
| `countLikeAsFiller(boolean)` | `count_like_as_filler` | Count "like" as a filler; the server default is false. |

`words()` holds every word, fillers included, as `ExplainWord` (`start`, `end` and `confidence` are
null when unavailable; `filler()`, `fillerBefore()` and `timingEstimated()` are false when the server
leaves them out). Times are seconds from the start of the audio; `Pause.afterWord()`,
`Pause.beforeWord()`, `InferredFiller.beforeWord()`, `LowConfidenceWord.index()` and
`SelfCorrection.words()` (first and last) are indexes into `words()`. `timing()` has `speechS`,
`wordsPerMinute` (non-filler words; null with no speech), `pauses` and `longestPauseS`; `fillers()`
has `count`, `words`, `inferred` and `approximate`; `selfCorrections()` are `repeat` or `restart`.
Errors are the same as for `read`, including the Free tier `daily_passage_limit`.

### phonemes, transcribe, g2p, health, warmup

`phonemes(audio)`: the IPA heard, with symbol timings. `transcribe(audio)`: a word transcript (up
to 60 s) with chunk boundaries. `g2p(text)`: the expected IPA for text, in the form the scorer
compares. `health()`: returned for HTTP 200 and 503; `status()` is `"loading"` while the model
loads, or `"error"`. `warmup()`: `POST /v1/warmup?source=sdk` starts the word model (used by
read, transcribe and explain) so the first of those calls doesn't wait for a cold start; it returns
at once with `status()` `"warming"`, `"warm"` or `"skipped"`, needs no API key and uses no minutes.
Call it when a user is about to record. Too many from one address throw `RateLimitException` at
once (not retried).

### Buying minutes: pricing, offers, purchases, checkout

```java
PricingResult p = lv.pricing();          // public prices; needs no API key
for (PricePack pack : p.packs()) {       // code, name, minutes, priceCents, priceUsd, rateUsdPerMinute
    System.out.println(pack.name() + ": " + pack.minutes() + " min for $" + pack.priceUsd());
}
lv.offers().offers();                    // your private custom offers: id, name, minutes, priceUsd, lastBuyOn
lv.purchases().purchases();              // newest first (up to 20): name, status, createdAt, paidAt

CheckoutResult c = lv.checkout(CheckoutRequest.pack("starter"));   // or CheckoutRequest.offer(offerId)
// open c.checkoutUrl() in a browser to pay
```

- `pricing()`: the packs on sale, their rates, the free minutes (`freeMinutes()`), how audio is
  billed (`billing()`) and when minutes expire (`expiry()`). It is the only call that needs no key.
- `offers()`: your account's private custom offers that can be bought now.
- `purchases()`: your recent purchases, newest first, and their state: `status()` is one of
  `PurchaseStatuses` (`OPEN`, `PAYMENT_PENDING`, `PAID`, `FAILED`, `EXPIRED`). A bank transfer
  shows as `payment_pending` until it clears.
- `checkout(request)`: starts a checkout for one pack (a code from `pricing()`) or one of your
  custom offers (an id from `offers()`). Open `checkoutUrl()` in a browser to pay; the minutes are
  added once payment clears (see `purchases()`). **Never retried**, for any error, so a failure
  can't open a second checkout. Errors: `unknown_pack` / `unknown_offer` (404) and
  `billing_unavailable` (503, buying minutes isn't available right now).

Money and rates (`priceUsd()`, `rateUsdPerMinute()`, `rateCentsPerMinute()`) are decimal strings
exactly as the server sends them: use `new BigDecimal(pack.priceUsd())`, never a `double`.

### Results

Every result record has camelCase accessors, boxed types (`Integer`, `Double`, `Boolean`) for
fields that may be absent, empty lists/maps instead of null, and `raw()` returning the full
response as a Jackson `JsonNode` (handy for fields newer than this SDK). Unknown fields are ignored.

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

### Configuration

| `LittleVoice.builder()` option | Default | Notes |
|---|---|---|
| `apiKey(String)` | env `LITTLEVOICE_API_KEY` | Sent as `Authorization: Bearer <key>`. Null/blank sends no key. |
| `baseUrl(String)` | env `LITTLEVOICE_BASE_URL`, else `https://api.littlevoicelabs.com` | Trailing `/` removed. |
| `timeout(Duration)` | 300 s | Per attempt (a 3-minute reading plus a GPU cold start). |
| `maxRetries(int)` | 2 | Retries after the first attempt (up to 3 attempts). |
| `httpClient(HttpClient)` | a new client | For proxies, custom TLS, or tests. |

Every API request sends `Accept: application/json` and `User-Agent: littlevoice-java/0.1.0`.

### Local server

A local server runs without keys:

```java
LittleVoice lv = LittleVoice.builder().baseUrl("http://127.0.0.1:8080").apiKey(null).build();
```

### Errors and retries

All exceptions are unchecked. Argument problems throw `IllegalArgumentException`; everything else
extends `LittleVoiceException`:

```
LittleVoiceException                also: an audio URL that can't be downloaded (non-2xx, over 50 MB)
├── ApiConnectionException          network failure, no HTTP response
│   └── ApiTimeoutException         an attempt exceeded the timeout
└── ApiException                    any non-2xx: getStatus(), getCode(), getMessage(), getDocsUrl(),
    │                               getBuyUrl(), getRetryAfter() (seconds), getUsage(), getBody(), getBodyJson()
    ├── AuthenticationException     401
    ├── InsufficientMinutesException 402 (getBuyUrl())
    ├── PermissionDeniedException   403
    └── RateLimitException          429 (getCode(): rate_limited / too_many_concurrent / daily_passage_limit)
```

(The other SDKs call these `LittleVoiceError`, `APIError`, ...; the hierarchy and codes are the same.)

**429 and 402 are different things:**

- **429 `RateLimitException`** means *slow down*. `rate_limited` (requests per minute) and
  `too_many_concurrent` are retried automatically, honouring `Retry-After` (capped at 60 s).
  `daily_passage_limit` (Free tier passage reads) is **not** retried: it resets at midnight UTC.
- **402 `InsufficientMinutesException`** means *out of prepaid minutes*. It is never retried;
  send the user to `getBuyUrl()`.

The SDK retries (up to `maxRetries`) connection errors, timeouts, HTTP 408, 502, 503, 504 and the
two retryable 429 codes. It never retries 402, `daily_passage_limit`, other 4xx, or 500. Without a
`Retry-After` header the delay is `min(0.5 * 2^attempt, 8)` seconds with ±25% jitter. Failed calls
are never billed, so retries are safe. `checkout()` is the exception: it is never retried, so a
failure can't open a second checkout; `warmup()` throws a 429 at once. A body without an `error` object (say, a proxy's HTML 502)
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

### Named values

Fields with a fixed set of values are plain strings, so a value a newer server adds never breaks
parsing. Compare them with these compile-time constants (they work as `switch` labels) and treat
anything else as unknown:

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
| `WarmupStatuses` | `WarmupResult.status()`: `WARMING`, `WARM`, `SKIPPED` |
| `PurchaseStatuses` | `Purchase.status()`: `OPEN`, `PAYMENT_PENDING`, `PAID`, `FAILED`, `EXPIRED` |
| `ErrorCodes` | `ApiException.getCode()`, e.g. `NO_SPEECH`, `AUDIO_TOO_LONG`, `WORD_SERVICE_UNAVAILABLE`, `BILLING_UNAVAILABLE`, `UNKNOWN_PACK` |

```java
for (ReadWord w : reading.words()) {
    switch (w.result()) {
        case ReadWordResults.CORRECT, ReadWordResults.SELF_CORRECTION -> { }
        case ReadWordResults.OMISSION -> System.out.println(w.word() + ": skipped");
        default -> System.out.println(w.word() + ": " + w.result());
    }
}
```

### Building and testing

```sh
./gradlew build        # compile, unit tests, javadoc, and a check that the samples are in the jar
```

No local JDK? Use Docker:

```sh
docker run --rm -u $(id -u):$(id -g) -e GRADLE_USER_HOME=/work/.gradle-home \
  -v "$PWD":/work -w /work gradle:8.10-jdk17 gradle build --no-daemon
```

Unit tests run against an in-process fake server. Live smoke tests use the bundled samples and run
only when `LITTLEVOICE_LIVE_BASE_URL` is set; the read, transcribe and explain live tests also need
`LITTLEVOICE_LIVE_READ=1`. The offers and purchases live tests need `LITTLEVOICE_API_KEY`; the
checkout live test is opt-in: it also needs `LITTLEVOICE_LIVE_CHECKOUT=1`. It expects one request
answered 503 `billing_unavailable`, so set it only against a server that can't sell minutes yet;
once Stripe is switched on there, the test would open a real checkout session.

## License

MIT. See [LICENSE](LICENSE).
