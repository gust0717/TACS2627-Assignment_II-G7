package pt.feup.tacs.tunnel.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Reading the log, and finding crashes (TEST.md 3.1). */
class LogPropertiesTest {

  @Test
  void parsesMessageAndTimeAndSkipsCommentsAndBlankLines() {
    assertEquals(
        List.of(new LogProperties.Event(1200, "In(Lane, Request(A))")),
        LogProperties.parse(List.of("# a comment", "", "In(Lane,  Request(A))  # 1200 ms")),
        "the message, its spaces collapsed, and its time");
  }

  @Test
  void findsNoCrashInANormalLog() {
    assertEquals(
        List.of(),
        LogProperties.crashes(LogProperties.parse(List.of("In(Lane, Request(A))  # 0 ms"))),
        "no crash line");
  }

  @Test
  void findsACrashLine() {
    assertEquals(
        List.of("Crash(Lane, java.lang.IllegalStateException)"),
        LogProperties.crashes(
            LogProperties.parse(List.of("Crash(Lane, java.lang.IllegalStateException)  # 5 ms"))),
        "a crash line");
  }
}
