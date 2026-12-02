package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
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

  /** Every (state, message) pair with no transition: the state stays and nothing is sent. */
  static Stream<Arguments> ignored() {
    List<Arguments> cases = new ArrayList<>();
    for (State state : State.values()) {
      if (state != State.RED) {
        cases.add(Arguments.of(state, new EndControllerMessage.Green(END)));
      }
      if (state != State.GREEN) {
        cases.add(Arguments.of(state, new EndControllerMessage.Red(END)));
      }
      if (state != State.TURNING_GREEN) {
        cases.add(Arguments.of(state, new EndControllerMessage.LightSet(END, Signal.GREEN)));
      }
      if (state != State.TURNING_RED) {
        cases.add(Arguments.of(state, new EndControllerMessage.LightSet(END, Signal.RED)));
      }
      // Messages naming the other end: a correctly wired system never sends them.
      cases.add(Arguments.of(state, new EndControllerMessage.Waiting(OTHER)));
      cases.add(Arguments.of(state, new EndControllerMessage.Entered(OTHER)));
      cases.add(Arguments.of(state, new EndControllerMessage.Exited(END)));
      cases.add(Arguments.of(state, new EndControllerMessage.Green(OTHER)));
      cases.add(Arguments.of(state, new EndControllerMessage.Red(OTHER)));
      cases.add(Arguments.of(state, new EndControllerMessage.LightSet(OTHER, Signal.GREEN)));
      cases.add(Arguments.of(state, new EndControllerMessage.LightSet(OTHER, Signal.RED)));
    }
    return cases.stream();
  }

  @ParameterizedTest
  @MethodSource("ignored")
  void everyOtherMessageIsIgnored(State state, EndControllerMessage message) {
    assertEquals(
        stay(state),
        EndControllerDecision.decide(END, state, message),
        "a message with no transition leaves the state unchanged and sends nothing");
  }

  @Test
  void nullArgumentsAreRefused() {
    EndControllerMessage waiting = new EndControllerMessage.Waiting(END);
    assertThrows(
        NullPointerException.class,
        () -> EndControllerDecision.decide(null, State.RED, waiting),
        "the end is required");
    assertThrows(
        NullPointerException.class,
        () -> EndControllerDecision.decide(END, null, waiting),
        "the state is required");
    assertThrows(
        NullPointerException.class,
        () -> EndControllerDecision.decide(END, State.RED, null),
        "the message is required");
  }
}
