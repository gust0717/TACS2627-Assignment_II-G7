package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

// Verifies: T24-T30
class LaneCoordinatorHandoffTest {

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
  void redAcknowledgementOnEmptyLaneStartsClearance() {
    LaneCoordinator.State closing =
        state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 0, false);

    assertEquals(
        decision(
            state(
                LaneCoordinator.Phase.CLEARANCE,
                LaneCoordinator.Direction.A,
                LaneCoordinator.Direction.B,
                0,
                1,
                0,
                true),
            new LaneCoordinator.StartClearance(LaneCoordinator.Direction.B)),
        LaneCoordinator.decide(
            closing,
            new LaneCoordinator.LightSet(LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED)),
        "red confirmation and an empty lane start all-red clearance");
  }

  @Test
  void finalExitAfterRedAcknowledgementStartsClearance() {
    LaneCoordinator.State closing =
        state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 0, 1, 1, true);

    assertEquals(
        decision(
            state(
                LaneCoordinator.Phase.CLEARANCE,
                LaneCoordinator.Direction.A,
                LaneCoordinator.Direction.B,
                0,
                1,
                0,
                true),
            new LaneCoordinator.StartClearance(LaneCoordinator.Direction.B)),
        LaneCoordinator.decide(closing, new LaneCoordinator.Exited(LaneCoordinator.Direction.A)),
        "the final exit after red confirmation starts all-red clearance");
  }

  @Test
  void requestsDuringHoldingAreCountedWithoutRestartingHold() {
    LaneCoordinator.State holding =
        state(LaneCoordinator.Phase.HOLDING, LaneCoordinator.Direction.A, null, 1, 1, 0, false);

    assertEquals(
        decision(
            state(
                LaneCoordinator.Phase.HOLDING, LaneCoordinator.Direction.A, null, 2, 1, 0, false)),
        LaneCoordinator.decide(holding, new LaneCoordinator.Request(LaneCoordinator.Direction.A)),
        "requests during the hold are latched without restarting its timer");
  }

  @Test
  void clearanceRequestRecomputesNextDirectionFromCurrentQueues() {
    LaneCoordinator.State clearance =
        state(
            LaneCoordinator.Phase.CLEARANCE,
            LaneCoordinator.Direction.A,
            LaneCoordinator.Direction.A,
            1,
            0,
            0,
            true);

    assertEquals(
        decision(
            state(
                LaneCoordinator.Phase.CLEARANCE,
                LaneCoordinator.Direction.A,
                LaneCoordinator.Direction.B,
                1,
                1,
                0,
                true)),
        LaneCoordinator.decide(clearance, new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
        "a new opposing request during clearance changes the next batch selection");
  }

  @Test
  void unmatchedExitDoesNotChangeTheState() {
    LaneCoordinator.State active =
        state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 0, 0, 0, false);

    assertEquals(
        decision(active),
        LaneCoordinator.decide(active, new LaneCoordinator.Exited(LaneCoordinator.Direction.B)),
        "an unmatched exit is ignored");
  }

  @Test
  void invalidEntryDoesNotChangeTheState() {
    LaneCoordinator.State active =
        state(LaneCoordinator.Phase.ACTIVE, LaneCoordinator.Direction.A, null, 0, 0, 0, false);

    assertEquals(
        decision(active),
        LaneCoordinator.decide(active, new LaneCoordinator.Entered(LaneCoordinator.Direction.B)),
        "an entry from the inactive direction is ignored");
  }

  @Test
  void holdExpiryCommandsRedAndMovesToClosing() {
    LaneCoordinator.State holding =
        state(LaneCoordinator.Phase.HOLDING, LaneCoordinator.Direction.A, null, 1, 1, 0, false);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.CLOSING, LaneCoordinator.Direction.A, null, 1, 1, 0, false),
            new LaneCoordinator.Red(LaneCoordinator.Direction.A)),
        LaneCoordinator.decide(
            holding, new LaneCoordinator.HoldExpired(LaneCoordinator.Direction.A)),
        "hold expiry starts closing by commanding the current green red");
  }

  @Test
  void clearanceExpiryOpensTheSelectedDirection() {
    LaneCoordinator.State clearance =
        state(
            LaneCoordinator.Phase.CLEARANCE,
            LaneCoordinator.Direction.A,
            LaneCoordinator.Direction.B,
            0,
            1,
            0,
            true);

    assertEquals(
        decision(
            state(LaneCoordinator.Phase.OPENING, LaneCoordinator.Direction.B, null, 0, 1, 0, false),
            new LaneCoordinator.Green(LaneCoordinator.Direction.B)),
        LaneCoordinator.decide(
            clearance, new LaneCoordinator.ClearanceExpired(LaneCoordinator.Direction.B)),
        "clearance expiry grants green to the selected next direction");
  }
}
