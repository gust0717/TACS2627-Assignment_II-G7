package pt.feup.tacs.tunnel.application;

import java.util.Objects;
import pt.feup.tacs.tunnel.application.actor.Actor;
import pt.feup.tacs.tunnel.application.port.EventRecorder;
import pt.feup.tacs.tunnel.application.port.MessagePort;
import pt.feup.tacs.tunnel.domain.DeviceMessage;
import pt.feup.tacs.tunnel.domain.EndControllerDecision;
import pt.feup.tacs.tunnel.domain.EndControllerMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** Runs one end's decisions (SPEC.md 3.3) on its own thread and sends what was decided. */
// Implements: T1-T6
public final class EndController extends Actor<EndControllerMessage> {

  private final LaneCoordinator.Direction direction;
  private final MessagePort<LaneCoordinator.Message> lane;
  private final MessagePort<DeviceMessage> device;
  private final EventRecorder events;
  private EndControllerDecision.State state = EndControllerDecision.State.RED;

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
    EndControllerDecision.Decision decision =
        EndControllerDecision.decide(direction, state, message);
    state = decision.state();
    for (EndControllerDecision.Action action : decision.actions()) {
      perform(action);
    }
  }

  private void perform(EndControllerDecision.Action action) {
    switch (action) {
      case EndControllerDecision.ToLane toLane -> {
        events.out(actorName(), toLane.message());
        lane.send(toLane.message());
      }
      case EndControllerDecision.ToDevice toDevice -> {
        events.out(actorName(), toDevice.message());
        device.send(toDevice.message());
      }
    }
  }

  private String actorName() {
    return "End" + direction;
  }
}
