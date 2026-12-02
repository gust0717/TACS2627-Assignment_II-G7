package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

// Verifies: T14, T17, T18, T26
class LaneCoordinatorRequestEdgeCasesTest {

  @Test
  void requestsAreCountedDuringClosingAndReevaluateClearanceSelection() {
    LaneCoordinator.Closing closing =
        new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 0, 0, 1, true);
    LaneCoordinator.Clearance servingA =
        new LaneCoordinator.Clearance(
            LaneCoordinator.Direction.B, LaneCoordinator.Direction.A, 1, 0);
    LaneCoordinator.Clearance servingB =
        new LaneCoordinator.Clearance(
            LaneCoordinator.Direction.A, LaneCoordinator.Direction.B, 0, 1);
    LaneCoordinator.Active activeB =
        new LaneCoordinator.Active(LaneCoordinator.Direction.B, 0, 1, 0);

    assertEquals(
        List.of(
            decision(new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 1, 0, 1, true)),
            decision(new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 0, 1, 1, true)),
            decision(
                new LaneCoordinator.Clearance(
                    LaneCoordinator.Direction.B, LaneCoordinator.Direction.A, 2, 0)),
            decision(
                new LaneCoordinator.Clearance(
                    LaneCoordinator.Direction.A, LaneCoordinator.Direction.B, 0, 2)),
            decision(
                new LaneCoordinator.Holding(LaneCoordinator.Direction.B, 1, 1, 0),
                new LaneCoordinator.StartHold(LaneCoordinator.Direction.B))),
        List.of(
            LaneCoordinator.decide(
                closing, new LaneCoordinator.Request(LaneCoordinator.Direction.A)),
            LaneCoordinator.decide(
                closing, new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
            LaneCoordinator.decide(
                servingA, new LaneCoordinator.Request(LaneCoordinator.Direction.A)),
            LaneCoordinator.decide(
                servingB, new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
            LaneCoordinator.decide(
                activeB, new LaneCoordinator.Request(LaneCoordinator.Direction.A))),
        "closing requests retain red state and queued requests select the next direction");
  }

  private static LaneCoordinator.Decision decision(
      LaneCoordinator.State state, LaneCoordinator.Action... actions) {
    return new LaneCoordinator.Decision(state, List.of(actions));
  }
}
