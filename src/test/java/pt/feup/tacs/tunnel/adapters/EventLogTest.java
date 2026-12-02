package pt.feup.tacs.tunnel.adapters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Verifies: D8, D13
class EventLogTest {

  @TempDir Path directory;

  @Test
  void recordsDeliveriesOutputsAndCrashesInOrder() throws IOException {
    EventLog log = new EventLog(2);
    log.received("Lane", "Request(A)");
    log.out("Lane", "Green(A)");
    log.crashed("DeviceA", new IllegalStateException("failed"));
    Path path = directory.resolve("nested/events.log");

    log.write(path);

    List<String> events =
        Files.readAllLines(path).stream()
            .map(line -> line.substring(0, line.indexOf("  # ")))
            .toList();
    assertEquals(
        List.of(
            "In(Lane, Request(A))",
            "Out(Lane, Green(A))",
            "Crash(DeviceA, java.lang.IllegalStateException: failed)"),
        events,
        "every observer event is written in sequence");
  }

  @Test
  void writesAnEmptyLogWithoutAParentDirectory() throws IOException {
    Path path = Path.of("empty-event-log-" + directory.getFileName() + ".log");
    try {
      new EventLog(1).write(path);

      assertEquals("", Files.readString(path), "an empty event log creates an empty file");
    } finally {
      Files.deleteIfExists(path);
    }
  }

  @Test
  void rejectsANonPositiveSpeedFactor() {
    assertThrows(
        IllegalArgumentException.class, () -> new EventLog(0), "event-log speed must be positive");
  }
}
