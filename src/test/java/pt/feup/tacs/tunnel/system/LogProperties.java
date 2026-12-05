package pt.feup.tacs.tunnel.system;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Direction;

/**
 * The whole-log checks of TEST.md 3.3, over the devices' lines, which stand for the real lights and
 * detectors (SPEC.md Table 4b).
 */
// Verifies: P1, P2
final class LogProperties {

  /** One log line: its message, with runs of spaces collapsed, and its time in ms. */
  record Event(long millis, String text) {}

  private static final Pattern LINE = Pattern.compile("^(.*?)\\s+#\\s*(\\d+)\\s*ms\\s*$");
  private static final Pattern LIGHT =
      Pattern.compile("^Out\\(Device([AB]), (Green|Red)\\(\\1\\)\\)$");
  private static final Pattern ENTERED =
      Pattern.compile("^Out\\(Device([AB]), Entered\\(\\1\\)\\)$");
  private static final Pattern EXITED =
      Pattern.compile("^Out\\(Device[AB], Exited\\(([AB])\\)\\)$");
  private static final Pattern REQUEST = Pattern.compile("^In\\(Lane, Request\\(([AB])\\)\\)$");
  private static final String GREEN = "Green";

  private LogProperties() {}

  static List<Event> parse(List<String> lines) {
    List<Event> events = new ArrayList<>();
    for (String line : lines) {
      Matcher matcher = LINE.matcher(line);
      if (!line.startsWith("#") && matcher.matches()) {
        String text = matcher.group(1).trim().replaceAll("\\s+", " ");
        events.add(new Event(Long.parseLong(matcher.group(2)), text));
      }
    }
    return events;
  }

  static List<String> crashes(List<Event> log) {
    return log.stream().map(Event::text).filter(text -> text.startsWith("Crash(")).toList();
  }

  /** P1: never both green; a change of direction waits for an empty lane and the all-red time. */
  static List<String> p1Violations(List<Event> log, Duration clearance) {
    Lane lane = new Lane(clearance.toMillis());
    for (Event event : log) {
      lane.accept(event);
    }
    return lane.violations;
  }

  /** P2: a request at a red light is followed by its green within the limit plus the slack. */
  static List<String> p2Violations(List<Event> log, Duration limit, Duration slack) {
    Lights lights = new Lights();
    long bound = limit.toMillis() + slack.toMillis();
    List<String> violations = new ArrayList<>();
    for (int index = 0; index < log.size(); index++) {
      Event event = log.get(index);
      Matcher light = LIGHT.matcher(event.text());
      Matcher request = REQUEST.matcher(event.text());
      if (light.matches()) {
        lights.set(end(light), GREEN.equals(light.group(2)), event.millis());
      } else if (request.matches() && !lights.isGreen(end(request))) {
        checkResponse(log, index, end(request), bound, violations);
      }
    }
    return violations;
  }

  private static void checkResponse(
      List<Event> log, int requestIndex, Direction end, long bound, List<String> violations) {
    Event request = log.get(requestIndex);
    long lastMillis = log.get(log.size() - 1).millis();
    String green = "Out(Device" + end + ", Green(" + end + "))";
    for (int index = requestIndex + 1; index < log.size(); index++) {
      Event event = log.get(index);
      if (event.text().equals(green)) {
        if (event.millis() - request.millis() > bound) {
          violations.add(request + ": green at " + end + " only at " + event.millis() + " ms");
        }
        return;
      }
    }
    if (lastMillis > request.millis() + bound) {
      violations.add(request + ": no green at " + end);
    }
  }

  private static Direction end(Matcher matcher) {
    return Direction.valueOf(matcher.group(1));
  }

  /** The state P1 needs: the lights, the vehicles inside by direction, when the lane emptied. */
  private static final class Lane {
    private final long clearanceMillis;
    private final Lights lights = new Lights();
    private final int[] inside = new int[Direction.values().length];
    private final long[] emptiedAt = new long[Direction.values().length];
    private final List<String> violations = new ArrayList<>();

    Lane(long clearanceMillis) {
      this.clearanceMillis = clearanceMillis;
    }

    void accept(Event event) {
      Matcher light = LIGHT.matcher(event.text());
      Matcher entered = ENTERED.matcher(event.text());
      Matcher exited = EXITED.matcher(event.text());
      if (light.matches()) {
        boolean green = GREEN.equals(light.group(2));
        if (green) {
          checkGreen(event, end(light));
        }
        lights.set(end(light), green, event.millis());
      } else if (entered.matches()) {
        inside[end(entered).ordinal()]++;
      } else if (exited.matches()) {
        exit(end(exited), event.millis());
      }
    }

    // An exit with no vehicle of that direction inside is not counted (TEST.md S4).
    private void exit(Direction from, long millis) {
      if (inside[from.ordinal()] > 0) {
        inside[from.ordinal()]--;
        emptiedAt[from.ordinal()] = millis;
      }
    }

    private void checkGreen(Event event, Direction end) {
      Direction other = end.opposite();
      if (lights.isGreen(other)) {
        violations.add(event + ": both lights green");
      }
      if (inside[other.ordinal()] > 0) {
        violations.add(event + ": " + inside[other.ordinal()] + " vehicle(s) from " + other);
      }
      long released = Math.max(lights.lastRedAt(other), emptiedAt[other.ordinal()]);
      if (lights.everGreen(other) && event.millis() - released < clearanceMillis) {
        violations.add(event + ": " + (event.millis() - released) + " ms of all-red");
      }
    }
  }

  /** The lights as the devices' outputs set them; both red at the start. */
  private static final class Lights {
    private final boolean[] green = new boolean[Direction.values().length];
    private final boolean[] wasGreen = new boolean[Direction.values().length];
    private final long[] redAt = new long[Direction.values().length];

    boolean isGreen(Direction direction) {
      return green[direction.ordinal()];
    }

    boolean everGreen(Direction direction) {
      return wasGreen[direction.ordinal()];
    }

    long lastRedAt(Direction direction) {
      return redAt[direction.ordinal()];
    }

    void set(Direction direction, boolean isGreen, long millis) {
      if (!isGreen && green[direction.ordinal()]) {
        redAt[direction.ordinal()] = millis;
      }
      green[direction.ordinal()] = isGreen;
      wasGreen[direction.ordinal()] |= isGreen;
    }
  }
}
