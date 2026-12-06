package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The whole-log check of P1 (TEST.md 3.3): each part has a log that breaks it. */
// Verifies: P1
class P1CheckTest {

  private static final Duration CLEARANCE = Duration.ofSeconds(5);
  private static final String GREEN_A = "Out(DeviceA, Green(A))  # 0 ms";
  private static final String ENTERED_A = "Out(DeviceA, Entered(A))  # 1000 ms";
  private static final String RED_A = "Out(DeviceA, Red(A))  # 30000 ms";

  private static List<String> p1(String... lines) {
    return LogProperties.p1Violations(LogProperties.parse(List.of(lines)), CLEARANCE);
  }

  @Test
  void aSafeHandoffKeepsP1() {
    assertEquals(
        List.of(),
        p1(
            GREEN_A,
            ENTERED_A,
            RED_A,
            "Out(DeviceB, Exited(A))  # 40000 ms",
            "Out(DeviceB, Green(B))  # 45000 ms"),
        "green at B after A's red, an empty lane and the all-red interval");
  }

  @Test
  void bothGreenBreaksP1() {
    assertFalse(p1(GREEN_A, "Out(DeviceB, Green(B))  # 9000 ms").isEmpty(), "the two lights green");
  }

  @Test
  void aVehicleStillInsideBreaksP1() {
    assertFalse(
        p1(GREEN_A, ENTERED_A, RED_A, "Out(DeviceB, Green(B))  # 40000 ms").isEmpty(),
        "green at B while a vehicle from A is still inside");
  }

  @Test
  void aShortAllRedAfterTheLastExitBreaksP1() {
    assertFalse(
        p1(
                GREEN_A,
                ENTERED_A,
                RED_A,
                "Out(DeviceB, Exited(A))  # 40000 ms",
                "Out(DeviceB, Green(B))  # 44999 ms")
            .isEmpty(),
        "green at B less than ALL_RED_CLEARANCE after the lane emptied");
  }

  @Test
  void aShortAllRedAfterTheRedBreaksP1() {
    assertFalse(
        p1(GREEN_A, RED_A, "Out(DeviceB, Green(B))  # 34000 ms").isEmpty(),
        "green at B less than ALL_RED_CLEARANCE after A's red");
  }

  @Test
  void anUnmatchedExitIsNotCountedForP1() {
    assertEquals(
        List.of(),
        p1(
            "Out(DeviceB, Exited(A))  # 0 ms",
            "Out(DeviceA, Green(A))  # 1000 ms",
            RED_A,
            "Out(DeviceB, Green(B))  # 35000 ms"),
        "an exit with no vehicle inside leaves the count at zero");
  }
}
