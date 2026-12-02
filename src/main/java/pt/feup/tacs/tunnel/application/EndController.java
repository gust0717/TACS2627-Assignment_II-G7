package pt.feup.tacs.tunnel.application;

import java.util.Objects;
import pt.feup.tacs.tunnel.application.actor.Actor;
import pt.feup.tacs.tunnel.application.port.EventRecorder;
import pt.feup.tacs.tunnel.application.port.MessagePort;
import pt.feup.tacs.tunnel.domain.DeviceMessage;
import pt.feup.tacs.tunnel.domain.EndControllerMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** Relays one end's sensor events, light commands, and acknowledgements. */
// Implements: T1-T6
public final class EndController extends Actor<EndControllerMessage> {

  private final LaneCoordinator.Direction direction;
  private final MessagePort<LaneCoordinator.Message> lane;
  private final MessagePort<DeviceMessage> device;
  private final EventRecorder events;

  public EndController(
      LaneCoordinator.Direction direction,
      MessagePort<LaneCoordinator.Message> lane,
      MessagePort<DeviceMessage> device,
      EventRecorder events) {
    this.direction = Objects.requireNonNull(direction, "direction");
    this.lane = Objects.requireNonNull(lane, "lane");
    this.device = Objects.requireNonNull(device, "device");
    this.events = Objects.requireNonNull(events, "events");
  }

  @Override
  protected void onMessage(EndControllerMessage message) {
    switch (message) {
      case EndControllerMessage.Waiting waiting -> forwardWaiting(waiting);
      case EndControllerMessage.Entered entered -> forwardEntered(entered);
      case EndControllerMessage.Exited exited -> forwardExited(exited);
      case EndControllerMessage.Green green -> commandGreen(green);
      case EndControllerMessage.Red red -> commandRed(red);
      case EndControllerMessage.LightSet lightSet -> forwardLightSet(lightSet);
    }
  }

  private void forwardWaiting(EndControllerMessage.Waiting waiting) {
    requireDirection(waiting.direction());
    LaneCoordinator.Request request = new LaneCoordinator.Request(direction);
    events.out(actorName(), request);
    lane.send(request);
  }

  private void forwardEntered(EndControllerMessage.Entered entered) {
    requireDirection(entered.direction());
    LaneCoordinator.Entered laneEvent = new LaneCoordinator.Entered(direction);
    events.out(actorName(), laneEvent);
    lane.send(laneEvent);
  }

  private void forwardExited(EndControllerMessage.Exited exited) {
    LaneCoordinator.Exited laneEvent = new LaneCoordinator.Exited(exited.direction());
    events.out(actorName(), laneEvent);
    lane.send(laneEvent);
  }

  private void commandGreen(EndControllerMessage.Green green) {
    requireDirection(green.direction());
    DeviceMessage.SetSignal command =
        new DeviceMessage.SetSignal(direction, LaneCoordinator.Signal.GREEN);
    events.out(actorName(), command);
    device.send(command);
  }

  private void commandRed(EndControllerMessage.Red red) {
    requireDirection(red.direction());
    DeviceMessage.SetSignal command =
        new DeviceMessage.SetSignal(direction, LaneCoordinator.Signal.RED);
    events.out(actorName(), command);
    device.send(command);
  }

  private void forwardLightSet(EndControllerMessage.LightSet lightSet) {
    requireDirection(lightSet.direction());
    LaneCoordinator.LightSet laneEvent = new LaneCoordinator.LightSet(direction, lightSet.signal());
    events.out(actorName(), laneEvent);
    lane.send(laneEvent);
  }

  private String actorName() {
    return "End" + direction;
  }

  private void requireDirection(LaneCoordinator.Direction messageDirection) {
    if (messageDirection != direction) {
      throw new IllegalArgumentException(
          "message for " + messageDirection + " sent to End" + direction);
    }
  }
}
