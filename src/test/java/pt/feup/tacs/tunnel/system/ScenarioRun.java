package pt.feup.tacs.tunnel.system;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import pt.feup.tacs.tunnel.launcher.Config;
import pt.feup.tacs.tunnel.launcher.Launcher;
import pt.feup.tacs.tunnel.launcher.TunnelRun;

/**
 * One run of a scenario: the system started through `launcher`, the lines it logs as they happen,
 * and its whole log once stopped (TEST.md 3.3, 3.4).
 */
final class ScenarioRun {

  /** How much faster than real time the scenarios run (TEST.md 3.4). */
  static final int SPEED_FACTOR = 10;

  private static final Duration POLL = Duration.ofMillis(5);

  private final Path logFile;
  private final List<String> live = new CopyOnWriteArrayList<>();
  private final TunnelRun system;
  private int lastInput;
  private List<LogProperties.Event> log;

  ScenarioRun(Path actualLog) {
    this.logFile = actualLog;
    this.system = Launcher.startSystem(new Config(actualLog, SPEED_FACTOR), live::add);
  }

  Path actualLog() {
    return logFile;
  }

  /** Sends one input; the lines logged from now on count as after it. */
  void input(Consumer<TunnelRun> input) {
    lastInput = live.size();
    input.accept(system);
  }

  /** Waits a real-system time, shortened by the speed factor. */
  void await(Duration realSystemTime) throws InterruptedException {
    Thread.sleep(scaled(realSystemTime).toMillis());
  }

  /** Waits until a line starting with {@code prefix} is logged after the last input. */
  boolean awaitLine(String prefix, Duration realSystemLimit) throws InterruptedException {
    long deadline = System.nanoTime() + scaled(realSystemLimit).toNanos();
    while (live.subList(lastInput, live.size()).stream().noneMatch(l -> l.startsWith(prefix))) {
      if (System.nanoTime() - deadline > 0) {
        return false;
      }
      Thread.sleep(POLL.toMillis());
    }
    return true;
  }

  /** Stops the system, the first time it is asked, and returns its whole log. */
  List<LogProperties.Event> stoppedLog() throws IOException {
    if (log == null) {
      system.stop();
      log = LogProperties.parse(Files.readAllLines(logFile, StandardCharsets.UTF_8));
    }
    return log;
  }

  /** Stops a system that a failed step left going, so that no thread outlives its scenario. */
  void stopIfRunning() throws IOException {
    if (log == null) {
      system.stop();
    }
  }

  private static Duration scaled(Duration realSystemTime) {
    return realSystemTime.dividedBy(SPEED_FACTOR);
  }
}
