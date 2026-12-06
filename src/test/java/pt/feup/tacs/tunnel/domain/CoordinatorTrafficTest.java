package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

// Verifies: T19-T22, T27, T28
class CoordinatorTrafficTest {

  private static final LaneCoordinator.Direction A = LaneCoordinator.Direction.A;
  private static final LaneCoordinator.Direction B = LaneCoordinator.Direction.B;

  @Test
  void entriesAreAcceptedOnlyForTheOpenDirectionWithWaitingVehicles() {
    LaneCoordinator.State active = new LaneCoordinator.Active(A, 1, 0, 0);
    LaneCoordinator.State noWaiting = new LaneCoordinator.Active(A, 0, 0, 0);
    LaneCoordinator.State holding = new LaneCoordinator.Holding(A, 1, 0, 0);
    LaneCoordinator.State closing = new LaneCoordinator.Closing(A, 1, 0, 0, false);
    LaneCoordinator.State redConfirmed = new LaneCoordinator.Closing(A, 1, 0, 0, true);
    LaneCoordinator.State idle = new LaneCoordinator.Idle();
    LaneCoordinator.State opening = new LaneCoordinator.Opening(A, 1, 0, false);
    LaneCoordinator.State clearance = new LaneCoordinator.Clearance(A, B, 0, 1);

    assertEquals(
        List.of(
            decision(new LaneCoordinator.Active(A, 0, 0, 1)),
            decision(noWaiting),
            decision(active),
            decision(new LaneCoordinator.Holding(A, 0, 0, 1)),
            decision(holding),
            decision(new LaneCoordinator.Closing(A, 0, 0, 1, false)),
            decision(redConfirmed),
            decision(closing),
            decision(idle),
            decision(opening),
            decision(clearance)),
        List.of(
            LaneCoordinator.decide(active, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(noWaiting, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(active, new LaneCoordinator.Entered(B)),
            LaneCoordinator.decide(holding, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(holding, new LaneCoordinator.Entered(B)),
            LaneCoordinator.decide(closing, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(redConfirmed, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(closing, new LaneCoordinator.Entered(B)),
            LaneCoordinator.decide(idle, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(opening, new LaneCoordinator.Entered(A)),
            LaneCoordinator.decide(clearance, new LaneCoordinator.Entered(A))),
        "red, empty, opposite, and transitional entries do not allocate the lane");
  }

  @Test
  void exitsOnlyDecrementTheMatchingOccupiedBatch() {
    LaneCoordinator.State active = new LaneCoordinator.Active(A, 0, 0, 1);
    LaneCoordinator.State emptyActive = new LaneCoordinator.Active(A, 0, 0, 0);
    LaneCoordinator.State holding = new LaneCoordinator.Holding(A, 0, 0, 1);
    LaneCoordinator.State emptyHolding = new LaneCoordinator.Holding(A, 0, 0, 0);
    LaneCoordinator.State closing = new LaneCoordinator.Closing(A, 0, 1, 1, false);
    LaneCoordinator.State confirmedClosing = new LaneCoordinator.Closing(A, 0, 1, 1, true);
    LaneCoordinator.State emptyClosing = new LaneCoordinator.Closing(A, 0, 1, 0, true);
    LaneCoordinator.State idle = new LaneCoordinator.Idle();
    LaneCoordinator.State opening = new LaneCoordinator.Opening(A, 1, 0, false);
    LaneCoordinator.State clearance = new LaneCoordinator.Clearance(A, B, 0, 1);

    assertEquals(
        List.of(
            decision(new LaneCoordinator.Active(A, 0, 0, 0)),
            decision(emptyActive),
            decision(active),
            decision(new LaneCoordinator.Holding(A, 0, 0, 0)),
            decision(emptyHolding),
            decision(holding),
            decision(new LaneCoordinator.Closing(A, 0, 1, 0, false)),
            decision(
                new LaneCoordinator.Clearance(A, B, 0, 1), new LaneCoordinator.StartClearance(B)),
            decision(emptyClosing),
            decision(closing),
            decision(idle),
            decision(opening),
            decision(clearance)),
        List.of(
            LaneCoordinator.decide(active, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(emptyActive, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(active, new LaneCoordinator.Exited(B)),
            LaneCoordinator.decide(holding, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(emptyHolding, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(holding, new LaneCoordinator.Exited(B)),
            LaneCoordinator.decide(closing, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(confirmedClosing, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(emptyClosing, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(closing, new LaneCoordinator.Exited(B)),
            LaneCoordinator.decide(idle, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(opening, new LaneCoordinator.Exited(A)),
            LaneCoordinator.decide(clearance, new LaneCoordinator.Exited(A))),
        "only a matching exit decrements occupancy and the final close exit starts clearance");
  }

  private static LaneCoordinator.Decision decision(
      LaneCoordinator.State state, LaneCoordinator.Action... actions) {
    return new LaneCoordinator.Decision(state, List.of(actions));
  }
}
