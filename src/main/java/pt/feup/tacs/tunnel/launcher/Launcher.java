package pt.feup.tacs.tunnel.launcher;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;
import pt.feup.tacs.tunnel.adapters.EndDevice;
import pt.feup.tacs.tunnel.adapters.EventLog;
import pt.feup.tacs.tunnel.application.EndController;
import pt.feup.tacs.tunnel.application.LaneCoordinatorActor;
import pt.feup.tacs.tunnel.application.actor.ActorId;
import pt.feup.tacs.tunnel.application.actor.ActorRef;
import pt.feup.tacs.tunnel.application.actor.ActorSystem;
import pt.feup.tacs.tunnel.application.actor.ActorSystemConfig;
import pt.feup.tacs.tunnel.application.port.MessagePort;
import pt.feup.tacs.tunnel.domain.DeviceMessage;
import pt.feup.tacs.tunnel.domain.EndControllerMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** Starts the application with its configuration. */
public final class Launcher {

  /** The event the launcher logs when it starts. */
  public static final String HELLO = "Out(Launcher, Hello)";

  private static final ActorId<LaneCoordinator.Message> LANE = new ActorId<>("Lane");
  private static final ActorId<EndControllerMessage> END_A = new ActorId<>("EndA");
  private static final ActorId<EndControllerMessage> END_B = new ActorId<>("EndB");
  private static final ActorId<DeviceMessage> DEVICE_A = new ActorId<>("DeviceA");
  private static final ActorId<DeviceMessage> DEVICE_B = new ActorId<>("DeviceB");

  private Launcher() {}

  /**
   * Starts the application: replaces the event log with the launcher's hello event.
   *
   * @param config the configuration to start with
   * @throws IOException if the event log cannot be written
   */
  public static void start(Config config) throws IOException {
    Path log = config.eventLog();
    Path parent = log.getParent();
    if (parent != null) {
      Files.createDirectories(parent);
    }
    Files.writeString(log, HELLO + "  # 0 ms" + "\n", UTF_8);
  }

  /** Starts all tunnel actors and returns the driver's input handles. */
  public static TunnelRun startSystem(Config config) {
    return startSystem(config, event -> {});
  }

  /**
   * Starts all tunnel actors, streaming each logged event to {@code liveOutput} as it happens.
   *
   * @param config the configuration to start with
   * @param liveOutput receives every event line; called from several threads, so it must be
   *     thread-safe
   * @return the driver's input handles
   */
  // Implements: D18
  public static TunnelRun startSystem(Config config, Consumer<String> liveOutput) {
    EventLog events = new EventLog(config.speedFactor(), liveOutput);
    ActorSystem actors = new ActorSystem(ActorSystemConfig.DEFAULT, events);

    ActorRef<LaneCoordinator.Message> lane = actors.ref(LANE);
    ActorRef<EndControllerMessage> endA = actors.ref(END_A);
    ActorRef<EndControllerMessage> endB = actors.ref(END_B);
    ActorRef<DeviceMessage> deviceA = actors.ref(DEVICE_A);
    ActorRef<DeviceMessage> deviceB = actors.ref(DEVICE_B);

    MessagePort<LaneCoordinator.Message> lanePort = lane::tell;
    MessagePort<EndControllerMessage> endAPort = endA::tell;
    MessagePort<EndControllerMessage> endBPort = endB::tell;
    MessagePort<DeviceMessage> deviceAPort = deviceA::tell;
    MessagePort<DeviceMessage> deviceBPort = deviceB::tell;

    actors.spawn(
        LANE,
        new LaneCoordinatorActor(
            Map.of(
                LaneCoordinator.Direction.A, endAPort,
                LaneCoordinator.Direction.B, endBPort),
            events,
            config.holdDuration(),
            config.clearanceDuration()));
    actors.spawn(
        END_A, new EndController(LaneCoordinator.Direction.A, lanePort, deviceAPort, events));
    actors.spawn(
        END_B, new EndController(LaneCoordinator.Direction.B, lanePort, deviceBPort, events));
    actors.spawn(DEVICE_A, new EndDevice(LaneCoordinator.Direction.A, endAPort, events));
    actors.spawn(DEVICE_B, new EndDevice(LaneCoordinator.Direction.B, endBPort, events));

    return new TunnelRun(
        actors,
        events,
        config,
        Map.of(LaneCoordinator.Direction.A, deviceA, LaneCoordinator.Direction.B, deviceB));
  }
}
