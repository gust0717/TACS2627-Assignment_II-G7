package pt.feup.tacs.tunnel.launcher;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import pt.feup.tacs.tunnel.adapters.EventLog;
import pt.feup.tacs.tunnel.application.actor.ActorRef;
import pt.feup.tacs.tunnel.application.actor.ActorSystem;
import pt.feup.tacs.tunnel.domain.DeviceMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** Driver-facing handles for one running tunnel simulation. */
public final class TunnelRun implements AutoCloseable {

  private final ActorSystem actors;
  private final EventLog events;
  private final Config config;
  private final Map<LaneCoordinator.Direction, ActorRef<DeviceMessage>> devices;
  private boolean stopped;

  TunnelRun(
      ActorSystem actors,
      EventLog events,
      Config config,
      Map<LaneCoordinator.Direction, ActorRef<DeviceMessage>> devices) {
    this.actors = Objects.requireNonNull(actors, "actors");
    this.events = Objects.requireNonNull(events, "events");
    this.config = Objects.requireNonNull(config, "config");
    this.devices = Map.copyOf(devices);
  }

  public void arrive(LaneCoordinator.Direction direction) {
    send(direction, new DeviceMessage.Arrive(direction));
  }

  public void enter(LaneCoordinator.Direction direction) {
    send(direction, new DeviceMessage.Enter(direction));
  }

  /** Reports that a vehicle traveling from {@code direction} has left at the other end. */
  public void exit(LaneCoordinator.Direction direction) {
    send(direction.opposite(), new DeviceMessage.Exit(direction));
  }

  public void stop() throws IOException {
    if (stopped) {
      return;
    }
    stopped = true;
    try {
      actors.stop();
    } finally {
      events.write(config.eventLog());
    }
  }

  @Override
  public void close() throws IOException {
    stop();
  }

  private void send(LaneCoordinator.Direction deviceDirection, DeviceMessage message) {
    if (stopped) {
      throw new IllegalStateException("the tunnel run is stopped");
    }
    events.out("Driver", message);
    devices.get(deviceDirection).tell(message);
  }
}
