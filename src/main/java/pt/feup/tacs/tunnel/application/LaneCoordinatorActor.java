package pt.feup.tacs.tunnel.application;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import pt.feup.tacs.tunnel.application.actor.Actor;
import pt.feup.tacs.tunnel.application.port.EventRecorder;
import pt.feup.tacs.tunnel.application.port.MessagePort;
import pt.feup.tacs.tunnel.domain.EndControllerMessage;
import pt.feup.tacs.tunnel.domain.LaneCoordinator;

/** Runs the pure lane-allocation decisions on the coordinator's actor thread. */
// Implements: T13-T30
public final class LaneCoordinatorActor extends Actor<LaneCoordinator.Message> {

  private static final String HOLD_TIMER = "opposite-request-hold";
  private static final String CLEARANCE_TIMER = "all-red-clearance";
  private static final String LANE = "Lane";

  private final Map<LaneCoordinator.Direction, MessagePort<EndControllerMessage>> ends;
  private final EventRecorder events;
  private final Duration holdDuration;
  private final Duration clearanceDuration;
  private LaneCoordinator.State state = new LaneCoordinator.Idle();

  public LaneCoordinatorActor(
      Map<LaneCoordinator.Direction, MessagePort<EndControllerMessage>> ends,
      EventRecorder events,
      Duration holdDuration,
      Duration clearanceDuration) {
    this.ends = Map.copyOf(ends);
    this.events = Objects.requireNonNull(events, "events");
    this.holdDuration = Objects.requireNonNull(holdDuration, "holdDuration");
    this.clearanceDuration = Objects.requireNonNull(clearanceDuration, "clearanceDuration");
    for (LaneCoordinator.Direction direction : LaneCoordinator.Direction.values()) {
      Objects.requireNonNull(this.ends.get(direction), "missing end port for " + direction);
    }
  }

  @Override
  protected void onMessage(LaneCoordinator.Message message) {
    LaneCoordinator.Decision decision = LaneCoordinator.decide(state, message);
    state = decision.state();
    for (LaneCoordinator.Action action : decision.actions()) {
      perform(action);
    }
  }

  private void perform(LaneCoordinator.Action action) {
    switch (action) {
      case LaneCoordinator.Green green ->
          send(green.direction(), new EndControllerMessage.Green(green.direction()));
      case LaneCoordinator.Red red ->
          send(red.direction(), new EndControllerMessage.Red(red.direction()));
      case LaneCoordinator.StartHold start ->
          startTimer(HOLD_TIMER, holdDuration, new LaneCoordinator.HoldExpired(start.direction()));
      case LaneCoordinator.StartClearance start ->
          startTimer(
              CLEARANCE_TIMER,
              clearanceDuration,
              new LaneCoordinator.ClearanceExpired(start.direction()));
    }
  }

  private void send(LaneCoordinator.Direction direction, EndControllerMessage message) {
    events.out(LANE, message);
    ends.get(direction).send(message);
  }
}
