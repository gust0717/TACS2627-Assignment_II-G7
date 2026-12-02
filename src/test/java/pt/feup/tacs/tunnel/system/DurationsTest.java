package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/** The `the system waits <duration>` grammar of TEST.md 3.3. */
class DurationsTest {

  @Test
  void addsAndSubtractsNamedTimes() {
    assertEquals(
        Duration.ofSeconds(85),
        Durations.parse("OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION"),
        "30 s + 60 s - 5 s");
    assertEquals(
        Duration.ofSeconds(150),
        Durations.parse("GREEN_RESPONSE_LIMIT + ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY"),
        "120 s + 5 s + 25 s");
  }

  @Test
  void readsLiteralTimes() {
    assertEquals(Duration.ofMillis(5500), Durations.parse("5 s + 500 ms"), "seconds and ms");
  }

  @Test
  void refusesWhatItCannotRead() {
    assertThrows(IllegalArgumentException.class, () -> Durations.parse("SOON"), "unknown name");
    assertThrows(IllegalArgumentException.class, () -> Durations.parse("5 min"), "unknown unit");
    assertThrows(
        IllegalArgumentException.class,
        () -> Durations.parse("EVENT_SEPARATION +"),
        "a dangling operator");
    assertThrows(
        IllegalArgumentException.class,
        () -> Durations.parse("EVENT_SEPARATION - GREEN_RESPONSE_LIMIT"),
        "a negative wait");
  }
}
