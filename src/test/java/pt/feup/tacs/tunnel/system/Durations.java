package pt.feup.tacs.tunnel.system;

import java.time.Duration;
import java.util.Map;
import pt.feup.tacs.tunnel.launcher.Config;

/**
 * Reads the durations of the feature files (TEST.md 3.3): a sum or difference of named times and
 * literal times, in real-system time.
 */
final class Durations {

  /** The minimum separation between ordered inputs (TEST.md 3.4). */
  static final Duration EVENT_SEPARATION = Duration.ofSeconds(5);

  private static final Map<String, Duration> NAMED =
      Map.of(
          "OPPOSITE_REQUEST_HOLD", Config.OPPOSITE_REQUEST_HOLD,
          "MAX_CROSSING_TIME", Config.MAX_CROSSING_TIME,
          "ALL_RED_CLEARANCE", Config.ALL_RED_CLEARANCE,
          "MAX_HANDOFF_DELAY", Config.MAX_HANDOFF_DELAY,
          "GREEN_RESPONSE_LIMIT", Config.GREEN_RESPONSE_LIMIT,
          "EVENT_SEPARATION", EVENT_SEPARATION);

  private Durations() {}

  static Duration parse(String expression) {
    String[] tokens = expression.trim().split("\\s+");
    Duration total = Duration.ZERO;
    int sign = 1;
    int index = 0;
    while (index < tokens.length) {
      Duration term;
      if (NAMED.containsKey(tokens[index])) {
        term = NAMED.get(tokens[index]);
        index++;
      } else if (index + 1 < tokens.length && tokens[index].matches("\\d+")) {
        term = literal(Long.parseLong(tokens[index]), tokens[index + 1], expression);
        index += 2;
      } else {
        throw new IllegalArgumentException("cannot read '" + tokens[index] + "' in: " + expression);
      }
      total = sign > 0 ? total.plus(term) : total.minus(term);
      if (index < tokens.length) {
        sign = operator(tokens[index], expression);
        index++;
        if (index == tokens.length) {
          throw new IllegalArgumentException("nothing after the last operator in: " + expression);
        }
      }
    }
    if (total.isNegative()) {
      throw new IllegalArgumentException("a negative wait: " + expression);
    }
    return total;
  }

  private static Duration literal(long amount, String unit, String expression) {
    return switch (unit) {
      case "s" -> Duration.ofSeconds(amount);
      case "ms" -> Duration.ofMillis(amount);
      default ->
          throw new IllegalArgumentException("unknown unit '" + unit + "' in: " + expression);
    };
  }

  private static int operator(String token, String expression) {
    return switch (token) {
      case "+" -> 1;
      case "-" -> -1;
      default -> throw new IllegalArgumentException("expected + or - in: " + expression);
    };
  }
}
