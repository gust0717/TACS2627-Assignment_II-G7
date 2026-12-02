package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

// Verifies: T23-T30
class LaneCoordinatorHandoffEdgeCasesTest {

  @Test
  void ignoresSignalsAndTimerExpirationsThatDoNotMatchTheCurrentPhase() {
    LaneCoordinator.State idle = new LaneCoordinator.Idle();
    LaneCoordinator.State opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 0, false);
    LaneCoordinator.State active = new LaneCoordinator.Active(LaneCoordinator.Direction.A, 0, 0, 1);
    LaneCoordinator.State holding =
        new LaneCoordinator.Holding(LaneCoordinator.Direction.A, 0, 1, 1);
    LaneCoordinator.State closing =
        new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 0, 1, 1, false);
    LaneCoordinator.State clearance =
        new LaneCoordinator.Clearance(
            LaneCoordinator.Direction.A, LaneCoordinator.Direction.B, 0, 1);

    assertEquals(
        List.of(
            unchanged(idle),
            unchanged(opening),
            unchanged(opening),
            unchanged(active),
            unchanged(holding),
            unchanged(closing),
            unchanged(clearance),
            unchanged(active),
            unchanged(holding),
            unchanged(clearance)),
        List.of(
            LaneCoordinator.decide(
                idle,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.A, LaneCoordinator.Signal.GREEN)),
            LaneCoordinator.decide(
                opening,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.B, LaneCoordinator.Signal.GREEN)),
            LaneCoordinator.decide(
                opening,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED)),
            LaneCoordinator.decide(
                active,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.A, LaneCoordinator.Signal.GREEN)),
            LaneCoordinator.decide(
                holding,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED)),
            LaneCoordinator.decide(
                closing,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.B, LaneCoordinator.Signal.RED)),
            LaneCoordinator.decide(
                clearance,
                new LaneCoordinator.LightSet(
                    LaneCoordinator.Direction.A, LaneCoordinator.Signal.RED)),
            LaneCoordinator.decide(
                active, new LaneCoordinator.HoldExpired(LaneCoordinator.Direction.A)),
            LaneCoordinator.decide(
                holding, new LaneCoordinator.HoldExpired(LaneCoordinator.Direction.B)),
            LaneCoordinator.decide(
                clearance, new LaneCoordinator.ClearanceExpired(LaneCoordinator.Direction.A))),
        "stale signals and timers leave the coordinator state unchanged");
  }

  @Test
  void clearanceSelectsFromBothQueuesAndReturnsIdleWhenNoVehicleWaits() {
    LaneCoordinator.Closing bothWait =
        new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 1, 1, 0, true);
    LaneCoordinator.Closing onlyA =
        new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 1, 0, 0, true);
    LaneCoordinator.Closing noWait =
        new LaneCoordinator.Closing(LaneCoordinator.Direction.A, 0, 0, 0, true);

    assertEquals(
        List.of(
            new LaneCoordinator.Decision(
                new LaneCoordinator.Clearance(
                    LaneCoordinator.Direction.A, LaneCoordinator.Direction.B, 1, 1),
                List.of(new LaneCoordinator.StartClearance(LaneCoordinator.Direction.B))),
            new LaneCoordinator.Decision(
                new LaneCoordinator.Clearance(
                    LaneCoordinator.Direction.A, LaneCoordinator.Direction.A, 1, 0),
                List.of(new LaneCoordinator.StartClearance(LaneCoordinator.Direction.A))),
            new LaneCoordinator.Decision(new LaneCoordinator.Idle(), List.of())),
        List.of(
            CoordinatorHandoff.startClearance(bothWait),
            CoordinatorHandoff.startClearance(onlyA),
            CoordinatorHandoff.startClearance(noWait)),
        "both queues alternate, a single queue stays selected, and an empty tunnel idles");
  }

  private static LaneCoordinator.Decision unchanged(LaneCoordinator.State state) {
    return new LaneCoordinator.Decision(state, List.of());
  }
}
