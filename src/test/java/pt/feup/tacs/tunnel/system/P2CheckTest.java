package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The whole-log check of P2 (TEST.md 3.3): each part has a log that breaks it. */
// Verifies: P2
class P2CheckTest {

  private static final Duration LIMIT = Duration.ofSeconds(120);
  private static final Duration SLACK = Duration.ofMillis(500);
  private static final String REQUEST_B = "In(Lane, Request(B))  # 1000 ms";

  private static List<String> p2(String... lines) {
    return LogProperties.p2Violations(LogProperties.parse(List.of(lines)), LIMIT, SLACK);
  }

  @Test
  void aRequestServedInTimeKeepsP2() {
    assertEquals(
        List.of(),
        p2(REQUEST_B, "Out(DeviceB, Green(B))  # 121500 ms", "In(Lane, Exited(A))  # 200000 ms"),
        "green within GREEN_RESPONSE_LIMIT plus SLACK");
  }

  @Test
  void aLateGreenBreaksP2() {
    assertFalse(
        p2(REQUEST_B, "Out(DeviceB, Green(B))  # 121501 ms").isEmpty(),
        "green later than GREEN_RESPONSE_LIMIT plus SLACK");
  }

  @Test
  void aRequestNeverServedBreaksP2WhenTheLogOutlastsTheBound() {
    assertFalse(
        p2(REQUEST_B, "In(Lane, Exited(A))  # 130000 ms").isEmpty(),
        "no green at all, and the log goes past the bound");
  }

  @Test
  void aRequestNotYetDueIsNotJudged() {
    assertEquals(
        List.of(),
        p2(REQUEST_B, "In(Lane, Exited(A))  # 60000 ms"),
        "the run stopped before the bound: nothing to judge");
  }

  @Test
  void aRequestWhileGreenIsNotABoundedResponse() {
    assertEquals(
        List.of(),
        p2(
            "Out(DeviceA, Green(A))  # 0 ms",
            "In(Lane, Request(A))  # 1000 ms",
            "In(Lane, Exited(B))  # 200000 ms"),
        "a request at a green light is already served");
  }
}
