package pt.feup.tacs.tunnel.domain;

import java.util.List;
import java.util.Objects;

/** Pure decisions for allocating the tunnel to one direction at a time. */
public final class LaneCoordinator {

  private static final String DIRECTION = "direction";
  private static final String NEGATIVE_COUNT = "vehicle counts must not be negative";

  public enum Direction {
    A,
    B;

    public Direction opposite() {
      return this == A ? B : A;
    }
  }

  public enum Phase {
    IDLE,
    OPENING,
    ACTIVE,
    HOLDING,
    CLOSING,
    CLEARANCE
  }

  public enum Signal {
    GREEN,
    RED;

    @Override
    public String toString() {
      return this == GREEN ? "Green" : "Red";
    }
  }

  public sealed interface State permits Idle, Opening, Active, Holding, Closing, Clearance {}

  public sealed interface Message
      permits Request, Entered, Exited, LightSet, HoldExpired, ClearanceExpired {}

  public sealed interface Action permits Green, Red, StartHold, StartClearance {}

  public record Idle() implements State {}

  public record Request(Direction direction) implements Message {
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
      requireCounts(waitingA, waitingB);
    }

    int waiting(Direction requestedDirection) {
      return requestedDirection == Direction.A ? waitingA : waitingB;
    }

    Opening withRequest(Direction requestedDirection, boolean holdWasStarted) {
      return new Opening(
          direction,
          requestedDirection == Direction.A ? Math.incrementExact(waitingA) : waitingA,
          requestedDirection == Direction.B ? Math.incrementExact(waitingB) : waitingB,
          holdStarted || holdWasStarted);
    }
  }

  public record Active(Direction direction, int waitingA, int waitingB, int inTunnel)
      implements State {
    public Active {
      Objects.requireNonNull(direction, DIRECTION);
      requireCounts(waitingA, waitingB, inTunnel);
    }
  }

  public record Holding(Direction direction, int waitingA, int waitingB, int inTunnel)
      implements State {
    public Holding {
      Objects.requireNonNull(direction, DIRECTION);
      requireCounts(waitingA, waitingB, inTunnel);
    }
  }

  public record Closing(
      Direction direction, int waitingA, int waitingB, int inTunnel, boolean redConfirmed)
      implements State {
    public Closing {
      Objects.requireNonNull(direction, DIRECTION);
      requireCounts(waitingA, waitingB, inTunnel);
    }
  }

  public record Clearance(Direction direction, Direction nextDirection, int waitingA, int waitingB)
      implements State {
    public Clearance {
      Objects.requireNonNull(direction, DIRECTION);
      Objects.requireNonNull(nextDirection, "nextDirection");
      requireCounts(waitingA, waitingB);
    }
  }

  public record Entered(Direction direction) implements Message {
    public Entered {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "Entered(" + direction + ")";
    }
  }

  public record Exited(Direction direction) implements Message {
    public Exited {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "Exited(" + direction + ")";
    }
  }

  public record LightSet(Direction direction, Signal signal) implements Message {
    public LightSet {
      Objects.requireNonNull(direction, DIRECTION);
      Objects.requireNonNull(signal, "signal");
    }

    @Override
    public String toString() {
      return "LightSet(" + direction + ", " + signal + ")";
    }
  }

  public record HoldExpired(Direction direction) implements Message {
    public HoldExpired {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "HoldExpired(" + direction + ")";
    }
  }

  public record ClearanceExpired(Direction direction) implements Message {
    public ClearanceExpired {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "ClearanceExpired(" + direction + ")";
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

  public record Red(Direction direction) implements Action {
    public Red {
      Objects.requireNonNull(direction, DIRECTION);
    }

    @Override
    public String toString() {
      return "Red(" + direction + ")";
    }
  }

  public record StartHold(Direction direction) implements Action {
    public StartHold {
      Objects.requireNonNull(direction, DIRECTION);
    }
  }

  public record StartClearance(Direction direction) implements Action {
    public StartClearance {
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
  public static Decision onRequest(State state, Request request) {
    return CoordinatorRequests.onRequest(state, request);
  }

  // Implements: T15, T16
  public static Decision onGreenConfirmed(Opening opening) {
    return CoordinatorRequests.onGreenConfirmed(opening);
  }

  // Implements: T17-T30
  public static Decision decide(State state, Message message) {
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(message, "message");
    return switch (message) {
      case Request request -> onRequest(state, request);
      case Entered entered -> CoordinatorTraffic.onEntered(state, entered);
      case Exited exited -> CoordinatorTraffic.onExited(state, exited);
      case LightSet lightSet -> CoordinatorHandoff.onLightSet(state, lightSet);
      case HoldExpired holdExpired -> CoordinatorHandoff.onHoldExpired(state, holdExpired);
      case ClearanceExpired clearanceExpired ->
          CoordinatorHandoff.onClearanceExpired(state, clearanceExpired);
    };
  }

  private static void requireCounts(int... counts) {
    for (int count : counts) {
      if (count < 0) {
        throw new IllegalArgumentException(NEGATIVE_COUNT);
      }
    }
  }
}
