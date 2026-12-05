package pt.feup.tacs.tunnel.domain;

import java.util.List;
import java.util.Objects;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Direction;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Signal;

/**
 * Pure decisions of one end controller (SPEC.md 3.3, "End controller"): given its end, its state
 * and a message, the next state and what to send. Every message with no transition is ignored.
 */
// Implements: T1-T6, D4
public final class EndControllerDecision {

  /** The controller's view of its own light. */
  public enum State {
    RED,
    TURNING_GREEN,
    GREEN,
    TURNING_RED
  }

  /** What the controller sends. */
  public sealed interface Action permits ToLane, ToDevice {}

  /** A message for the lane coordinator. */
  public record ToLane(LaneCoordinator.Message message) implements Action {
    public ToLane {
      Objects.requireNonNull(message, "message");
    }
  }

  /** A command for the end's device. */
  public record ToDevice(DeviceMessage message) implements Action {
    public ToDevice {
      Objects.requireNonNull(message, "message");
    }
  }

  /** The next state and the actions, in the order they are sent. */
  public record Decision(State state, List<Action> actions) {
    public Decision {
      Objects.requireNonNull(state, "state");
      actions = List.copyOf(actions);
    }
  }

  private EndControllerDecision() {}

  /**
   * Decides the controller's response to one message.
   *
   * @param end the controller's end
   * @param state its current state
   * @param message the message received
   * @return the next state and the messages to send
   */
  public static Decision decide(Direction end, State state, EndControllerMessage message) {
    Objects.requireNonNull(end, "end");
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(message, "message");
    return switch (message) {
      case EndControllerMessage.Waiting waiting ->
          forwardIf(state, waiting.direction() == end, new LaneCoordinator.Request(end));
      case EndControllerMessage.Entered entered ->
          forwardIf(state, entered.direction() == end, new LaneCoordinator.Entered(end));
      case EndControllerMessage.Exited exited ->
          forwardIf(
              state,
              exited.direction() == end.opposite(),
              new LaneCoordinator.Exited(exited.direction()));
      case EndControllerMessage.Green green ->
          command(
              state, green.direction() == end, State.RED, State.TURNING_GREEN, end, Signal.GREEN);
      case EndControllerMessage.Red red ->
          command(state, red.direction() == end, State.GREEN, State.TURNING_RED, end, Signal.RED);
      case EndControllerMessage.LightSet lightSet -> acknowledge(end, state, lightSet);
    };
  }

  // T1, T2: sensor events are forwarded in every state, the state unchanged.
  private static Decision forwardIf(State state, boolean ownEvent, LaneCoordinator.Message event) {
    return ownEvent ? new Decision(state, List.of(new ToLane(event))) : ignore(state);
  }

  // T3, T5: a light command is passed to the device only from the state it changes.
  private static Decision command(
      State state, boolean ownEnd, State from, State to, Direction end, Signal signal) {
    return ownEnd && state == from
        ? new Decision(to, List.of(new ToDevice(new DeviceMessage.SetSignal(end, signal))))
        : ignore(state);
  }

  // T4, T6: the device's confirmation of the change under way is acknowledged to the coordinator.
  private static Decision acknowledge(
      Direction end, State state, EndControllerMessage.LightSet lightSet) {
    if (lightSet.direction() != end) {
      return ignore(state);
    }
    State from = lightSet.signal() == Signal.GREEN ? State.TURNING_GREEN : State.TURNING_RED;
    State to = lightSet.signal() == Signal.GREEN ? State.GREEN : State.RED;
    return state == from
        ? new Decision(
            to, List.of(new ToLane(new LaneCoordinator.LightSet(end, lightSet.signal()))))
        : ignore(state);
  }

  private static Decision ignore(State state) {
    return new Decision(state, List.of());
  }
}
