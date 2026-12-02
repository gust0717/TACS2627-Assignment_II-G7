package pt.feup.tacs.tunnel.launcher;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

/**
 * The configuration the application is started with.
 *
 * @param eventLog the file every logged event is written to
 * @param speedFactor the factor by which controller timers are shortened
 */
public record Config(Path eventLog, int speedFactor) {

  private static final int MIN_SPEED_FACTOR = 1;

  public static final Duration OPPOSITE_REQUEST_HOLD = Duration.ofSeconds(30);
  public static final Duration MAX_CROSSING_TIME = Duration.ofSeconds(60);
  public static final Duration ALL_RED_CLEARANCE = Duration.ofSeconds(5);
  public static final Duration MAX_HANDOFF_DELAY = Duration.ofSeconds(25);
  public static final Duration GREEN_RESPONSE_LIMIT = Duration.ofSeconds(120);

  public Config {
    Objects.requireNonNull(eventLog, "eventLog");
    if (speedFactor < MIN_SPEED_FACTOR) {
      throw new IllegalArgumentException("speedFactor must be positive");
    }
  }

  public Config(Path eventLog) {
    this(eventLog, 1);
  }

  /** Returns the configuration used when the application is run from the command line. */
  public static Config defaults() {
    return new Config(Path.of("target", "events.log"), 1);
  }

  public Duration holdDuration() {
    return OPPOSITE_REQUEST_HOLD.dividedBy(speedFactor);
  }

  public Duration clearanceDuration() {
    return ALL_RED_CLEARANCE.dividedBy(speedFactor);
  }
}
