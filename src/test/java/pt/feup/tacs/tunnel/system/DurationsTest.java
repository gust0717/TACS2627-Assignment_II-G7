package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The `the system waits <duration>` grammar of TEST.md 3.3. */
class DurationsTest {

  @ParameterizedTest
  @CsvSource({
    "OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION, 85000",
    "GREEN_RESPONSE_LIMIT + ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY, 150000",
    "5 s + 500 ms, 5500",
    "EVENT_SEPARATION, 5000"
  })
  void readsNamedAndLiteralTimes(String expression, long millis) {
    assertEquals(Duration.ofMillis(millis), Durations.parse(expression), expression);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "SOON",
        "5 min",
        "EVENT_SEPARATION +",
        "EVENT_SEPARATION * 2",
        "EVENT_SEPARATION - GREEN_RESPONSE_LIMIT"
      })
  void refusesWhatItCannotRead(String expression) {
    assertThrows(
        IllegalArgumentException.class,
        () -> Durations.parse(expression),
        "refused: " + expression);
  }
}
