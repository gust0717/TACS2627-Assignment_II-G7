package pt.feup.tacs.tunnel.domain;

import java.util.Objects;

/** Pure decisions for allocating the tunnel to one direction at a time. */
public final class LaneCoordinator {

  public enum Direction {
    A,
    B
  }

  public record Request(Direction direction) {
    public Request {
      Objects.requireNonNull(direction, "direction");
    }

    @Override
    public String toString() {
      return "Request(" + direction + ")";
    }
  }

  public record Opening(Direction direction) {
    public Opening {
      Objects.requireNonNull(direction, "direction");
    }
  }

  public record Green(Direction direction) {
    public Green {
      Objects.requireNonNull(direction, "direction");
    }

    @Override
    public String toString() {
      return "Green(" + direction + ")";
    }
  }

  public record Decision(Opening state, Green action) {
    public Decision {
      Objects.requireNonNull(state, "state");
      Objects.requireNonNull(action, "action");
    }
  }

  private LaneCoordinator() {}

  // Implements: T13
  public static Decision onFirstRequest(Request request) {
    Objects.requireNonNull(request, "request");
    Direction direction = request.direction();
    return new Decision(new Opening(direction), new Green(direction));
  }
}
