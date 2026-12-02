package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import pt.feup.tacs.tunnel.domain.EndControllerDecision.Decision;
import pt.feup.tacs.tunnel.domain.EndControllerDecision.State;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Direction;
import pt.feup.tacs.tunnel.domain.LaneCoordinator.Signal;

/** The end controller's sneak paths (SPEC.md 3.3): every message with no transition is ignored. */
// Verifies: T1-T6
class EndControllerIgnoredMessagesTest {

  private static final Direction END = Direction.A;
  private static final Direction OTHER = Direction.B;
  private static final EndControllerMessage WAITING = new EndControllerMessage.Waiting(END);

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
        new Decision(state, List.of()),
        EndControllerDecision.decide(END, state, message),
        "a message with no transition leaves the state unchanged and sends nothing");
  }

  @Test
  void theEndIsRequired() {
    assertThrows(
        NullPointerException.class,
        () -> EndControllerDecision.decide(null, State.RED, WAITING),
        "the end is required");
  }

  @Test
  void theStateIsRequired() {
    assertThrows(
        NullPointerException.class,
        () -> EndControllerDecision.decide(END, null, WAITING),
        "the state is required");
  }

  @Test
  void theMessageIsRequired() {
    assertThrows(
        NullPointerException.class,
        () -> EndControllerDecision.decide(END, State.RED, null),
        "the message is required");
  }
}
