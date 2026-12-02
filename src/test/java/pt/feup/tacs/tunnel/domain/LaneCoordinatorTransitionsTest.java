package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

// Verifies: T17-T30
class LaneCoordinatorTransitionsTest {

  private static LaneCoordinator.State state(
      LaneCoordinator.Phase phase,
      LaneCoordinator.Direction direction,
      LaneCoordinator.Direction nextDirection,
      int waitingA,
      int waitingB,
      int inTunnel,
      boolean redConfirmed) {
    return switch (phase) {
      case IDLE -> new LaneCoordinator.Idle();
      case OPENING -> new LaneCoordinator.Opening(direction, waitingA, waitingB, false);
      case ACTIVE -> new LaneCoordinator.Active(direction, waitingA, waitingB, inTunnel);
      case HOLDING -> new LaneCoordinator.Holding(direction, waitingA, waitingB, inTunnel);
      case CLOSING ->
          new LaneCoordinator.Closing(direction, waitingA, waitingB, inTunnel, redConfirmed);
      case CLEARANCE -> new LaneCoordinator.Clearance(direction, nextDirection, waitingA, waitingB);
    };
  }

  private static LaneCoordinator.Decision decision(
      LaneCoordinator.State state, LaneCoordinator.Action... actions) {
    return new LaneCoordinator.Decision(state, List.of(actions));
  }

  @Test
  void activeDirectionRequestIsCounted() {
    LaneCoordinator.State active =
        state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 1, 0, 0, false);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 2, 0, 0, false)),
        LaneCoordinator.decide(active, new LaneCoordinator.Request(LaneCoordinator.Direction.A)),
        "same-direction traffic is queued while the light remains green");
  }

  @Test
  void greenAcknowledgementStartsHoldForPreviouslyQueuedOppositeDirection() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 1, false);

    assertEquals(
        decision(
            new LaneCoordinator.Holding(LaneCoordinator.Direction.A, 1, 1, 0),
            new LaneCoordinator.StartHold(LaneCoordinator.Direction.A)),
        LaneCoordinator.onGreenConfirmed(opening),
        "an already-queued opposing direction starts a fresh hold at green acknowledgement");
  }

  @Test
  void firstOppositeRequestMovesActiveDirectionToHolding() {
    LaneCoordinator.State active =
        state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 1, 0, 0, false);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.HOLDING, LaneCoordinator.Direction.A, null, 1, 1, 0, false),
            new LaneCoordinator.StartHold(LaneCoordinator.Direction.A)),
        LaneCoordinator.decide(active, new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
        "an opposing request starts the hold exactly when it first arrives");
  }

  @Test
  void validEntryDecrementsWaitingAndIncrementsOccupancy() {
    LaneCoordinator.State active =
        state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 1, 0, 0, false);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 0, 0, 1, false)),
        LaneCoordinator.decide(active, new LaneCoordinator.Entered(LaneCoordinator.Direction.A)),
        "a valid entry is counted in the lane");
  }

  @Test
  void entryOrderedBeforeRedAcknowledgementIsCountedWhileClosing() {
    LaneCoordinator.State closing =
        state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 1, 1, 0, false);

    assertEquals(
        decision(
            state(
                LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 1, false)),
        LaneCoordinator.decide(closing, new LaneCoordinator.Entered(LaneCoordinator.Direction.A)),
        "an entry before the red acknowledgement extends the batch");
  }

  @Test
  void matchingExitDecrementsOccupancy() {
    LaneCoordinator.State active =
        state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 0, 0, 1, false);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 0, 0, 0, false)),
        LaneCoordinator.decide(active, new LaneCoordinator.Exited(LaneCoordinator.Direction.A)),
        "a matching exit removes one vehicle from the lane");
  }

  @Test
  void lastExitBeforeRedAcknowledgementWaitsInClosing() {
    LaneCoordinator.State closing =
        state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 1, false);

    assertEquals(
        decision(
            state(
                LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 0, false)),
        LaneCoordinator.decide(closing, new LaneCoordinator.Exited(LaneCoordinator.Direction.A)),
        "the empty lane waits for the red acknowledgement");
  }

  @Test
  void redAcknowledgementWhileOccupiedIsRemembered() {
    LaneCoordinator.State closing =
        state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 1, false);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 1, true)),
        LaneCoordinator.decide(
            closing,
            new LaneCoordinator.LightSet(LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED)),
        "the red acknowledgement is remembered until the final vehicle exits");
  }
}
