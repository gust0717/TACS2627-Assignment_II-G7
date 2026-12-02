package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The whole-log checks of TEST.md 3.3: each part has a log that breaks it. */
// Verifies: P1, P2
class LogPropertiesTest {

  private static final Duration CLEARANCE = Duration.ofSeconds(5);
  private static final Duration LIMIT = Duration.ofSeconds(120);
  private static final Duration SLACK = Duration.ofMillis(500);

  private static List<LogProperties.Event> log(String... lines) {
    return LogProperties.parse(List.of(lines));
  }

  private static List<String> p1(String... lines) {
    return LogProperties.p1Violations(log(lines), CLEARANCE);
  }

  private static List<String> p2(String... lines) {
    return LogProperties.p2Violations(log(lines), LIMIT, SLACK);
  }

  @Test
  void parsesMessageAndTimeAndSkipsCommentsAndBlankLines() {
    assertEquals(
        List.of(new LogProperties.Event(1200, "In(Lane, Request(A))")),
        log("# a comment", "", "In(Lane,  Request(A))  # 1200 ms"),
        "the message, its spaces collapsed, and its time");
  }

  @Test
  void aSafeHandoffKeepsP1() {
    assertEquals(
        List.of(),
        p1(
            "Out(DeviceA, Green(A))  # 0 ms",
            "Out(DeviceA, Entered(A))  # 1000 ms",
            "Out(DeviceA, Red(A))  # 30000 ms",
            "Out(DeviceB, Exited(A))  # 40000 ms",
            "Out(DeviceB, Green(B))  # 45000 ms"),
        "green at B after A's red, an empty lane and the all-red interval");
  }

  @Test
  void bothGreenBreaksP1() {
    assertFalse(
        p1("Out(DeviceA, Green(A))  # 0 ms", "Out(DeviceB, Green(B))  # 9000 ms").isEmpty(),
        "the two lights green together");
  }

  @Test
  void aVehicleStillInsideBreaksP1() {
    assertFalse(
        p1(
                "Out(DeviceA, Green(A))  # 0 ms",
                "Out(DeviceA, Entered(A))  # 1000 ms",
                "Out(DeviceA, Red(A))  # 30000 ms",
                "Out(DeviceB, Green(B))  # 40000 ms")
            .isEmpty(),
        "green at B while a vehicle from A is still inside");
  }

  @Test
  void aShortAllRedIntervalBreaksP1() {
    assertFalse(
        p1(
                "Out(DeviceA, Green(A))  # 0 ms",
                "Out(DeviceA, Entered(A))  # 1000 ms",
                "Out(DeviceA, Red(A))  # 30000 ms",
                "Out(DeviceB, Exited(A))  # 40000 ms",
                "Out(DeviceB, Green(B))  # 44999 ms")
            .isEmpty(),
        "green at B less than ALL_RED_CLEARANCE after the lane emptied");
    assertFalse(
        p1(
                "Out(DeviceA, Green(A))  # 0 ms",
                "Out(DeviceA, Red(A))  # 30000 ms",
                "Out(DeviceB, Green(B))  # 34000 ms")
            .isEmpty(),
        "green at B less than ALL_RED_CLEARANCE after A's red");
  }

  @Test
  void anUnmatchedExitIsNotCountedForP1() {
    assertEquals(
        List.of(),
        p1(
            "Out(DeviceB, Exited(A))  # 0 ms",
            "Out(DeviceA, Green(A))  # 1000 ms",
            "Out(DeviceA, Red(A))  # 30000 ms",
            "Out(DeviceB, Green(B))  # 35000 ms"),
        "an exit with no vehicle inside leaves the count at zero");
  }

  @Test
  void aRequestServedInTimeKeepsP2() {
    assertEquals(
        List.of(),
        p2(
            "In(Lane, Request(B))  # 1000 ms",
            "Out(DeviceB, Green(B))  # 121500 ms",
            "In(Lane, Exited(A))  # 200000 ms"),
        "green within GREEN_RESPONSE_LIMIT plus SLACK");
  }

  @Test
  void aLateGreenBreaksP2() {
    assertFalse(
        p2("In(Lane, Request(B))  # 1000 ms", "Out(DeviceB, Green(B))  # 121501 ms").isEmpty(),
        "green later than GREEN_RESPONSE_LIMIT plus SLACK");
  }

  @Test
  void aRequestNeverServedBreaksP2OnlyWhenTheLogOutlastsTheBound() {
    assertFalse(
        p2("In(Lane, Request(B))  # 1000 ms", "In(Lane, Exited(A))  # 130000 ms").isEmpty(),
        "no green at all, and the log goes past the bound");
    assertEquals(
        List.of(),
        p2("In(Lane, Request(B))  # 1000 ms", "In(Lane, Exited(A))  # 60000 ms"),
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

  @Test
  void crashLinesAreFound() {
    assertTrue(
        LogProperties.crashes(log("In(Lane, Request(A))  # 0 ms")).isEmpty(), "no crash line");
    assertEquals(
        List.of("Crash(Lane, java.lang.IllegalStateException)"),
        LogProperties.crashes(log("Crash(Lane, java.lang.IllegalStateException)  # 5 ms")),
        "a crash line");
  }
}
