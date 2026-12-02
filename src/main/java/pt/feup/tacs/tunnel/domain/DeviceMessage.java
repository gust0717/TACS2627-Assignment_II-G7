package pt.feup.tacs.tunnel.domain;

import java.util.Objects;

/** Inputs and signal commands accepted by a simulated end device. */
public sealed interface DeviceMessage
    permits DeviceMessage.Arrive, DeviceMessage.Enter, DeviceMessage.Exit, DeviceMessage.SetSignal {

  private static LaneCoordinator.Direction requireDirection(LaneCoordinator.Direction direction) {
    return Objects.requireNonNull(direction, "direction");
  }

  record Arrive(LaneCoordinator.Direction direction) implements DeviceMessage {
    public Arrive {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Arrive(" + direction + ")";
    }
  }

  record Enter(LaneCoordinator.Direction direction) implements DeviceMessage {
    public Enter {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Enter(" + direction + ")";
    }
  }

  record Exit(LaneCoordinator.Direction direction) implements DeviceMessage {
    public Exit {
      direction = requireDirection(direction);
    }

    @Override
    public String toString() {
      return "Exit(" + direction + ")";
    }
  }

  record SetSignal(LaneCoordinator.Direction direction, LaneCoordinator.Signal signal)
      implements DeviceMessage {
    public SetSignal {
      direction = requireDirection(direction);
      Objects.requireNonNull(signal, "signal");
    }

    @Override
    public String toString() {
      return signal + "(" + direction + ")";
    }
  }
}
