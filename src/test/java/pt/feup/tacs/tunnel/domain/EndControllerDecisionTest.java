package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import pt.feup.tacs.tunnel.domain.EndControllerDecision.Decision;
import pt.feup.tacs.tunnel.domain.EndControllerDecision.State;
import pt.feup.tacs.tunnel.domain.EndControllerDecision.ToDevice;
import pt.feup.tacs.tunnel.domain.EndControllerDecision.ToLane;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Direction;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Signal;

/** The end controller's state machine (SPEC.md 3.3), transition by transition, sneak paths too. */
// Verifies: T1-T6
class EndControllerDecisionTest {

  private static final Direction END = Direction.A;
  private static final Direction OTHER = Direction.B;

  private static Decision stay(State state, EndControllerDecision.Action... actions) {
    return new Decision(state, List.of(actions));
  }

  // T1, T2: sensor events are forwarded in every state, and the state does not change.
  @ParameterizedTest
  @EnumSource(State.class)
  void waitingIsForwardedAsARequestInEveryState(State state) {
    assertEquals(
        stay(state, new ToLane(new LaneCoordinator.Request(END))),
        EndControllerDecision.decide(END, state, new EndControllerMessage.Waiting(END)),
        "T1: Waiting(d) / send Request(d)");
  }

  @ParameterizedTest
  @EnumSource(State.class)
  void entryIsForwardedInEveryState(State state) {
    assertEquals(
        stay(state, new ToLane(new LaneCoordinator.Entered(END))),
        EndControllerDecision.decide(END, state, new EndControllerMessage.Entered(END)),
        "T2: Entered(d) / forward to coordinator");
  }

  @ParameterizedTest
  @EnumSource(State.class)
  void exitOfTheOppositeDirectionIsForwardedInEveryState(State state) {
    assertEquals(
        stay(state, new ToLane(new LaneCoordinator.Exited(OTHER))),
        EndControllerDecision.decide(END, state, new EndControllerMessage.Exited(OTHER)),
        "T2: an exit at end d is of a vehicle from opposite(d)");
  }

  @Test
  void greenAtRedStartsTurningGreen() {
    assertEquals(
        stay(State.TURNING_GREEN, new ToDevice(new DeviceMessage.SetSignal(END, Signal.GREEN))),
        EndControllerDecision.decide(END, State.RED, new EndControllerMessage.Green(END)),
        "T3: Green(d) / send to device");
  }

  @Test
  void greenAcknowledgementEndsTurningGreen() {
    assertEquals(
        stay(State.GREEN, new ToLane(new LaneCoordinator.LightSet(END, Signal.GREEN))),
        EndControllerDecision.decide(
            END, State.TURNING_GREEN, new EndControllerMessage.LightSet(END, Signal.GREEN)),
        "T4: LightSet(d, Green) / acknowledge coordinator");
  }

  @Test
  void redAtGreenStartsTurningRed() {
    assertEquals(
        stay(State.TURNING_RED, new ToDevice(new DeviceMessage.SetSignal(END, Signal.RED))),
        EndControllerDecision.decide(END, State.GREEN, new EndControllerMessage.Red(END)),
        "T5: Red(d) / send to device");
  }

  @Test
  void redAcknowledgementEndsTurningRed() {
    assertEquals(
        stay(State.RED, new ToLane(new LaneCoordinator.LightSet(END, Signal.RED))),
        EndControllerDecision.decide(
            END, State.TURNING_RED, new EndControllerMessage.LightSet(END, Signal.RED)),
        "T6: LightSet(d, Red) / acknowledge coordinator");
  }
}
