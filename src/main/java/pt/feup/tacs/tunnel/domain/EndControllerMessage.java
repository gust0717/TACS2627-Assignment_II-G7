package pt.feup.tacs.tunnel.domain;

import java.util.Objects;

/** Sensor events, signal commands, and acknowledgements exchanged at one tunnel end. */
public sealed interface EndControllerMessage
    permits EndControllerMessage.Waiting,
        EndControllerMessage.Entered,
        EndControllerMessage.Exited,
        EndControllerMessage.Green,
        EndControllerMessage.Red,
        EndControllerMessage.LightSet {

  private static LaneCoordinator.Direction requireDirection(LaneCoordinator.Direction direction) {
    return Objects.requireNonNull(direction, "direction");
  }

  record Waiting(LaneCoordinator.Direction direction) implements EndControllerMessage {
    public Waiting {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Waiting(" + direction + ")";
    }
  }

  record Entered(LaneCoordinator.Direction direction) implements EndControllerMessage {
    public Entered {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Entered(" + direction + ")";
    }
  }

  record Exited(LaneCoordinator.Direction direction) implements EndControllerMessage {
    public Exited {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Exited(" + direction + ")";
    }
  }

  record Green(LaneCoordinator.Direction direction) implements EndControllerMessage {
    public Green {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Green(" + direction + ")";
    }
  }

  record Red(LaneCoordinator.Direction direction) implements EndControllerMessage {
    public Red {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Red(" + direction + ")";
    }
  }

  record LightSet(LaneCoordinator.Direction direction, LaneCoordinator.Signal signal)
      implements EndControllerMessage {
    public LightSet {
      direction = requireDirection(direction);
      Objects.requireNonNull(signal, "signal");
    }

    @Override
    public String toString() {
      return "LightSet(" + direction + ", " + signal + ")";
    }
  }
}
