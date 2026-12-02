package pt.feup.tacs.tunnel.adapters;

import java.util.Objects;
import pt.feup.tacs.tunnel.application.actor.Actor;
import pt.feup.tacs.tunnel.application.port.EventRecorder;
import pt.feup.tacs.tunnel.application.port.MessagePort;
import pt.feup.tacs.tunnel.domain.DeviceMessage;
import pt.feup.tacs.tunnel.domain.EndControllerMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** Simulates one end's vehicle detector and traffic light. */
// Implements: T7-T12
public final class EndDevice extends Actor<DeviceMessage> {

  private final LaneCoordinator.Direction direction;
  private final MessagePort<EndControllerMessage> controller;
  private final EventRecorder events;
  private LaneCoordinator.Signal signal = LaneCoordinator.Signal.RED;
  private int waitingCount;

  public EndDevice(
      LaneCoordinator.Direction direction,
      MessagePort<EndControllerMessage> controller,
      EventRecorder events) {
    this.direction = Objects.requireNonNull(direction, "direction");
    this.controller = Objects.requireNonNull(controller, "controller");
    this.events = Objects.requireNonNull(events, "events");
  }

  @Override
  protected void onMessage(DeviceMessage message) {
    switch (message) {
      case DeviceMessage.Arrive arrive -> arrive(arrive);
      case DeviceMessage.Enter enter -> enter(enter);
      case DeviceMessage.Exit exit -> exit(exit);
      case DeviceMessage.SetSignal setSignal -> setSignal(setSignal);
    }
  }

  private void arrive(DeviceMessage.Arrive arrive) {
    requireDirection(arrive.direction());
    waitingCount = Math.incrementExact(waitingCount);
    send(new EndControllerMessage.Waiting(direction));
  }

  private void enter(DeviceMessage.Enter enter) {
    requireDirection(enter.direction());
    if (signal == LaneCoordinator.Signal.GREEN && waitingCount > 0) {
      waitingCount--;
      send(new EndControllerMessage.Entered(direction));
    }
  }

  private void exit(DeviceMessage.Exit exit) {
    if (exit.direction() != direction.opposite()) {
      throw new IllegalArgumentException(
          "vehicle from " + exit.direction() + " cannot exit at " + direction);
    }
    send(new EndControllerMessage.Exited(exit.direction()));
  }

  private void setSignal(DeviceMessage.SetSignal command) {
    requireDirection(command.direction());
    if (signal != command.signal()) {
      events.out(deviceName(), command);
      signal = command.signal();
      send(new EndControllerMessage.LightSet(direction, signal));
    }
  }

  private void send(EndControllerMessage message) {
    events.out(deviceName(), message);
    controller.send(message);
  }

  private String deviceName() {
    return "Device" + direction;
  }

  private void requireDirection(LaneCoordinator.Direction messageDirection) {
    if (messageDirection != direction) {
      throw new IllegalArgumentException(
          "message for " + messageDirection + " sent to Device" + direction);
    }
  }
}
