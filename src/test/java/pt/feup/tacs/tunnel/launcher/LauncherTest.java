package pt.feup.tacs.tunnel.launcher;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

class LauncherTest {

  private static final List<String> HELLO_LOG = List.of("Out(Launcher, Hello)  # 0 ms");
  private static final Path NO_PARENT_LOG = Path.of("events-noparent.log");
  private static final String EVENT_LOG_FILE = "events.log";
  private static final int SPEED_FACTOR = 10;
  private static final Duration SYSTEM_HANDOFF_WAIT =
      Config.OPPOSITE_REQUEST_HOLD
          .plus(Config.ALL_RED_CLEARANCE)
          .dividedBy(SPEED_FACTOR)
          .plusSeconds(1);

  @TempDir Path dir;

  @AfterEach
  void deleteLogWithoutParent() throws IOException {
    Files.deleteIfExists(NO_PARENT_LOG);
  }

  @Test
  void startWritesHelloEvent() throws IOException {
    Path log = dir.resolve("a/b/" + EVENT_LOG_FILE);
    Launcher.start(new Config(log));
    assertEquals(
        HELLO_LOG, Files.readAllLines(log, UTF_8), "start creates the missing directories");
  }

  @Test
  void startOverwritesExistingLog() throws IOException {
    Path log = dir.resolve(EVENT_LOG_FILE);
    Files.writeString(log, "old\n", UTF_8);
    Launcher.start(new Config(log));
    assertEquals(HELLO_LOG, Files.readAllLines(log, UTF_8), "start replaces the old log");
  }

  @Test
  void startAcceptsPathWithoutParent() throws IOException {
    Launcher.start(new Config(NO_PARENT_LOG));
    assertEquals(
        HELLO_LOG,
        Files.readAllLines(NO_PARENT_LOG, UTF_8),
        "start writes a log without a parent directory");
  }

  @Test
  void defaultsPointToTargetEventsLog() {
    assertEquals(
        Path.of("target", EVENT_LOG_FILE),
        Config.defaults().eventLog(),
        "the default log is target/events.log");
  }

  // Verifies: T13-T30, D8, D13
  @Test
  void systemServesAQueuedOppositeDirectionAfterTheClearance()
      throws IOException, InterruptedException {
    Path log = dir.resolve("system/events.log");
    try (TunnelRun run = Launcher.startSystem(new Config(log, SPEED_FACTOR))) {
      run.arrive(LaneCoordinator.Direction.A);
      run.arrive(LaneCoordinator.Direction.B);
      Thread.sleep(SYSTEM_HANDOFF_WAIT.toMillis());
    }

    List<String> events = Files.readAllLines(log, UTF_8);
    int greenA = indexOf(events, "Out(DeviceA, Green(A))");
    int greenB = indexOf(events, "Out(DeviceB, Green(B))");
    boolean aGoesFirst = greenA < greenB;
    int firstGreen = Math.min(greenA, greenB);
    int firstRed = indexOf(events, aGoesFirst ? "Out(DeviceA, Red(A))" : "Out(DeviceB, Red(B))");
    int secondGreen =
        indexOf(events, aGoesFirst ? "Out(DeviceB, Green(B))" : "Out(DeviceA, Green(A))");
    assertTrue(
        greenA >= 0 && greenB >= 0 && firstRed > firstGreen && secondGreen > firstRed,
        "both directions receive green, with red between the first and second green: " + events);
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
