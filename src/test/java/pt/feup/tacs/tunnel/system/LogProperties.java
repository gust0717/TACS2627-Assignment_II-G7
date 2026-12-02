package pt.feup.tacs.tunnel.system;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
      if (!line.isBlank() && !line.startsWith("#") && matcher.matches()) {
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
    Lights lights = new Lights();
    Map<Direction, Integer> inside = counts();
    Map<Direction, Long> emptied = new EnumMap<>(Direction.class);
    List<String> violations = new ArrayList<>();
    for (Event event : log) {
      Matcher light = LIGHT.matcher(event.text());
      Matcher entered = ENTERED.matcher(event.text());
      Matcher exited = EXITED.matcher(event.text());
      if (light.matches()) {
        Direction end = Direction.valueOf(light.group(1));
        if (GREEN.equals(light.group(2))) {
          checkGreen(event, end, lights, inside, emptied, clearance, violations);
        }
        lights.set(end, GREEN.equals(light.group(2)), event.millis());
      } else if (entered.matches()) {
        inside.merge(Direction.valueOf(entered.group(1)), 1, Integer::sum);
      } else if (exited.matches()) {
        Direction from = Direction.valueOf(exited.group(1));
        if (inside.get(from) > 0) {
          inside.merge(from, -1, Integer::sum);
          if (inside.get(from) == 0) {
            emptied.put(from, event.millis());
          }
        }
      }
    }
    return violations;
  }

  private static void checkGreen(
      Event event,
      Direction end,
      Lights lights,
      Map<Direction, Integer> inside,
      Map<Direction, Long> emptied,
      Duration clearance,
      List<String> violations) {
    Direction other = end.opposite();
    if (lights.green(other)) {
      violations.add(event + ": both lights green");
    }
    if (inside.get(other) > 0) {
      violations.add(event + ": " + inside.get(other) + " vehicle(s) from " + other + " inside");
    }
    if (lights.everGreen(other)) {
      long released = Math.max(lights.lastRed(other), emptied.getOrDefault(other, 0L));
      if (event.millis() - released < clearance.toMillis()) {
        violations.add(
            event + ": only " + (event.millis() - released) + " ms of all-red after " + other);
      }
    }
  }

  /** P2: a request at a red light is followed by its green within the limit plus the slack. */
  static List<String> p2Violations(List<Event> log, Duration limit, Duration slack) {
    Lights lights = new Lights();
    long end = log.isEmpty() ? 0 : log.get(log.size() - 1).millis();
    long bound = limit.toMillis() + slack.toMillis();
    List<String> violations = new ArrayList<>();
    for (int index = 0; index < log.size(); index++) {
      Event event = log.get(index);
      Matcher light = LIGHT.matcher(event.text());
      Matcher request = REQUEST.matcher(event.text());
      if (light.matches()) {
        lights.set(Direction.valueOf(light.group(1)), GREEN.equals(light.group(2)), event.millis());
      } else if (request.matches() && !lights.green(Direction.valueOf(request.group(1)))) {
        Direction direction = Direction.valueOf(request.group(1));
        Long green = nextGreen(log, index, direction);
        if (green == null ? end > event.millis() + bound : green - event.millis() > bound) {
          violations.add(
              event
                  + ": green at "
                  + direction
                  + (green == null ? " never" : " at " + green)
                  + " ms");
        }
      }
    }
    return violations;
  }

  private static Long nextGreen(List<Event> log, int from, Direction direction) {
    String green = "Out(Device" + direction + ", Green(" + direction + "))";
    for (int index = from + 1; index < log.size(); index++) {
      if (log.get(index).text().equals(green)) {
        return log.get(index).millis();
      }
    }
    return null;
  }

  private static Map<Direction, Integer> counts() {
    Map<Direction, Integer> counts = new EnumMap<>(Direction.class);
    for (Direction direction : Direction.values()) {
      counts.put(direction, 0);
    }
    return counts;
  }

  /** The lights as the devices' outputs set them; both red at the start. */
  private static final class Lights {
    private final Map<Direction, Boolean> green = new EnumMap<>(Direction.class);
    private final Map<Direction, Long> lastRed = new EnumMap<>(Direction.class);

    boolean green(Direction direction) {
      return green.getOrDefault(direction, false);
    }

    boolean everGreen(Direction direction) {
      return green.containsKey(direction);
    }

    long lastRed(Direction direction) {
      return lastRed.getOrDefault(direction, 0L);
    }

    void set(Direction direction, boolean isGreen, long millis) {
      if (!isGreen && green(direction)) {
        lastRed.put(direction, millis);
      }
      if (isGreen || green.containsKey(direction)) {
        green.put(direction, isGreen);
      }
    }
  }
}
