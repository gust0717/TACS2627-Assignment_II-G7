package pt.feup.tacs.tunnel.domain;

import java.util.List;
import java.util.Objects;

/** Pure decisions for allocating the tunnel to one direction at a time. */
public final class LaneCoordinator {

  private static final String DIRECTION = "direction";

  public enum Direction {
    A,
    B;

    public Direction opposite() {
      return this == A ? B : A;
    }
  }

  public sealed interface State permits Opening, Active, Holding {}

  public sealed interface Action permits Green, StartHold {}

  public record Request(Direction direction) {
    public Request {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "Request(" + direction + ")";
    }
  }

  public record Opening(Direction direction, int waitingA, int waitingB, boolean holdStarted)
      implements State {
    public Opening {
      Objects.requireNonNull(direction, DIRECTION);
      if (waitingA < 0 || waitingB < 0) {
        throw new IllegalArgumentException("waiting counts must not be negative");
      }
    }

    int waiting(Direction requestedDirection) {
      return requestedDirection == Direction.A ? waitingA : waitingB;
    }

    Opening withRequest(Direction requestedDirection, boolean startHold) {
      int nextWaitingA = waitingA + (requestedDirection == Direction.A ? 1 : 0);
      int nextWaitingB = waitingB + (requestedDirection == Direction.B ? 1 : 0);
      return new Opening(direction, nextWaitingA, nextWaitingB, holdStarted || startHold);
    }
  }

  public record Active(Direction direction, int waitingA, int waitingB) implements State {
    public Active {
      Objects.requireNonNull(direction, DIRECTION);
      if (waitingA < 0 || waitingB < 0) {
        throw new IllegalArgumentException("waiting counts must not be negative");
      }
    }
  }

  public record Holding(Direction direction, int waitingA, int waitingB) implements State {
    public Holding {
      Objects.requireNonNull(direction, DIRECTION);
      if (waitingA < 0 || waitingB < 0) {
        throw new IllegalArgumentException("waiting counts must not be negative");
      }
    }
  }

  public record Green(Direction direction) implements Action {
    public Green {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "Green(" + direction + ")";
    }
  }

  public record StartHold(Direction direction) implements Action {
    public StartHold {
      Objects.requireNonNull(direction, DIRECTION);
    }
  }

  public record Decision(State state, List<Action> actions) {
    public Decision {
      Objects.requireNonNull(state, "state");
      actions = List.copyOf(actions);
    }
  }

  private LaneCoordinator() {}

  // Implements: T13
  public static Decision onFirstRequest(Request request) {
    Objects.requireNonNull(request, "request");
    Direction direction = request.direction();
    int waitingA = direction == Direction.A ? 1 : 0;
    int waitingB = direction == Direction.B ? 1 : 0;
    return new Decision(
        new Opening(direction, waitingA, waitingB, false), List.of(new Green(direction)));
  }

  // Implements: T14
  public static Decision onRequest(Opening opening, Request request) {
    Objects.requireNonNull(opening, "opening");
    Objects.requireNonNull(request, "request");
    boolean startHold =
        request.direction() == opening.direction().opposite() && !opening.holdStarted();
    return new Decision(
        opening.withRequest(request.direction(), startHold),
        startHold ? List.of(new StartHold(opening.direction())) : List.of());
  }

  // Implements: T15, T16
  public static Decision onGreenConfirmed(Opening opening) {
    Objects.requireNonNull(opening, "opening");
    Direction opposite = opening.direction().opposite();
    if (opening.waiting(opposite) > 0) {
      return new Decision(
          new Holding(opening.direction(), opening.waitingA(), opening.waitingB()), List.of());
    }
    return new Decision(
        new Active(opening.direction(), opening.waitingA(), opening.waitingB()), List.of());
  }
}
