package pt.feup.tacs.tunnel.system;

import java.time.Duration;
import java.util.Map;
import pt.feup.tacs.tunnel.launcher.Config;

/**
 * Reads the durations of the feature files (TEST.md 3.3): a sum or difference of named times and
 * literal times (`5 s`, `500 ms`), in real-system time.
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

  /** A term read from the tokens, and the index of the token after it. */
  private record Term(Duration duration, int next) {}

  private Durations() {}

  static Duration parse(String expression) {
    String[] tokens = expression.trim().split("\\s+");
    Term first = term(tokens, 0, expression);
    Duration total = first.duration();
    int index = first.next();
    while (index < tokens.length) {
      boolean plus = plus(tokens[index], expression);
      Term term = term(tokens, index + 1, expression);
      total = plus ? total.plus(term.duration()) : total.minus(term.duration());
      index = term.next();
    }
    if (total.isNegative()) {
      throw new IllegalArgumentException("a negative wait: " + expression);
    }
    return total;
  }

  private static Term term(String[] tokens, int index, String expression) {
    if (index >= tokens.length) {
      throw new IllegalArgumentException("a time is missing in: " + expression);
    }
    if (NAMED.containsKey(tokens[index])) {
      return new Term(NAMED.get(tokens[index]), index + 1);
    }
    if (index + 1 < tokens.length && tokens[index].matches("\\d+")) {
      long amount = Long.parseLong(tokens[index]);
      return new Term(literal(amount, tokens[index + 1], expression), index + 2);
    }
    throw new IllegalArgumentException("cannot read '" + tokens[index] + "' in: " + expression);
  }

  private static Duration literal(long amount, String unit, String expression) {
    return switch (unit) {
      case "s" -> Duration.ofSeconds(amount);
      case "ms" -> Duration.ofMillis(amount);
      default ->
          throw new IllegalArgumentException("unknown unit '" + unit + "' in: " + expression);
    };
  }

  private static boolean plus(String token, String expression) {
    return switch (token) {
      case "+" -> true;
      case "-" -> false;
      default -> throw new IllegalArgumentException("expected + or - in: " + expression);
    };
  }
}
