package pt.feup.tacs.tunnel.adapters;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import pt.feup.tacs.tunnel.application.actor.ActorObserver;
import pt.feup.tacs.tunnel.application.port.EventRecorder;

/** Thread-safe project event log, written after the actor system has stopped. */
// Implements: D18
public final class EventLog implements ActorObserver, EventRecorder {

  private static final int MIN_SPEED_FACTOR = 1;

  private final long startedNanos = System.nanoTime();
  private final int speedFactor;
  private final AtomicLong sequence = new AtomicLong();
  private final ConcurrentNavigableMap<Long, String> events = new ConcurrentSkipListMap<>();
  private final Consumer<String> liveOutput;

  public EventLog(int speedFactor) {
    this(speedFactor, event -> {});
  }

  /**
   * Creates an event log that also streams each recorded line to {@code liveOutput}.
   *
   * @param speedFactor the factor by which elapsed times are scaled
   * @param liveOutput the thread-safe live event consumer
   */
  public EventLog(int speedFactor, Consumer<String> liveOutput) {
    if (speedFactor < MIN_SPEED_FACTOR) {
      throw new IllegalArgumentException("speedFactor must be positive");
    }
    this.speedFactor = speedFactor;
    this.liveOutput = Objects.requireNonNull(liveOutput, "liveOutput");
  }

  @Override
  public void received(String actor, Object message) {
    append("In(" + actor + ", " + message + ")");
  }

  @Override
  public void crashed(String actor, Throwable problem) {
    append("Crash(" + actor + ", " + problem + ")");
  }

  @Override
  public void out(String actor, Object message) {
    append("Out(" + actor + ", " + message + ")");
  }

  public void write(Path path) throws IOException {
    Path parent = path.getParent();
    if (parent != null) {
      Files.createDirectories(parent);
    }
    String content = String.join("\n", events.values());
    if (!content.isEmpty()) {
      content += "\n";
    }
    Files.writeString(path, content, UTF_8);
  }

  private void append(String event) {
    long elapsedMillis =
        Math.multiplyExact(System.nanoTime() - startedNanos, speedFactor) / 1_000_000;
    long order = sequence.getAndIncrement();
    String line = event + "  # " + elapsedMillis + " ms";
    events.put(order, line);
    liveOutput.accept(line);
  }
}
