package pt.feup.tacs.tunnel.launcher;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

// Verifies: T1-T12, D8
class TunnelRunTest {

  private static final String EVENT_LOG_FILE = "events.log";
  private static final int SPEED_FACTOR = 10;
  private static final Duration EVENT_SEPARATION = Duration.ofSeconds(5).dividedBy(SPEED_FACTOR);

  @TempDir Path directory;

  @Test
  void configRejectsNonPositiveSpeedFactor() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new Config(directory.resolve(EVENT_LOG_FILE), 0),
        "the speed factor must be positive");
  }

  @Test
  void systemAcceptsAWaitingVehicleAndRecordsItsExit() throws IOException, InterruptedException {
    Path log = directory.resolve("vehicle").resolve(EVENT_LOG_FILE);
    try (TunnelRun run = Launcher.startSystem(new Config(log, SPEED_FACTOR))) {
      run.arrive(LaneCoordinator.Direction.A);
      Thread.sleep(EVENT_SEPARATION.toMillis());
      run.enter(LaneCoordinator.Direction.A);
      Thread.sleep(EVENT_SEPARATION.toMillis());
      run.exit(LaneCoordinator.Direction.A);
      Thread.sleep(EVENT_SEPARATION.toMillis());
    }

    List<String> events = Files.readAllLines(log, UTF_8);
    assertTrue(
        indexOf(events, "Out(DeviceA, Green(A))") >= 0
            && indexOf(events, "In(Lane, Entered(A))") >= 0
            && indexOf(events, "In(Lane, Exited(A))") >= 0,
        "the green end accepts entry and reports the vehicle's exit: " + events);
  }

  @Test
  void stoppedRunRejectsFurtherDriverMessages() throws IOException {
    Path log = directory.resolve("stopped").resolve(EVENT_LOG_FILE);
    try (TunnelRun run = Launcher.startSystem(new Config(log, SPEED_FACTOR))) {
      run.stop();

      assertThrows(
          IllegalStateException.class,
          () -> run.arrive(LaneCoordinator.Direction.A),
          "driver inputs are rejected after shutdown");
    }
  }

  private static int indexOf(List<String> events, String expected) {
    for (int index = 0; index < events.size(); index++) {
      if (events.get(index).startsWith(expected)) {
        return index;
      }
    }
    return -1;
  }
}
