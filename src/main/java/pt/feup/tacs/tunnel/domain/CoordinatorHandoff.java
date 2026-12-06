package pt.feup.tacs.tunnel.domain;

import java.util.List;

/** Decisions for timers and safe changes between traffic directions. */
final class CoordinatorHandoff {

  private CoordinatorHandoff() {}

  static LaneCoordinator.Decision onLightSet(
      LaneCoordinator.State state, LaneCoordinator.LightSet lightSet) {
    return switch (state) {
      case LaneCoordinator.Opening opening
          when lightSet.direction() == opening.direction()
              && lightSet.signal() == LaneCoordinator.Signal.GREEN ->
          CoordinatorRequests.onGreenConfirmed(opening);
      case LaneCoordinator.Idle ignored -> unchanged(state);
      case LaneCoordinator.Opening ignored -> unchanged(state);
      case LaneCoordinator.Active ignored -> unchanged(state);
      case LaneCoordinator.Holding ignored -> unchanged(state);
      case LaneCoordinator.Closing closing
          when lightSet.direction() == closing.direction()
              && lightSet.signal() == LaneCoordinator.Signal.RED ->
          afterRedConfirmation(closing);
      case LaneCoordinator.Closing ignored -> unchanged(state);
      case LaneCoordinator.Clearance ignored -> unchanged(state);
    };
  }

  static LaneCoordinator.Decision onHoldExpired(
      LaneCoordinator.State state, LaneCoordinator.HoldExpired expired) {
    if (state instanceof LaneCoordinator.Holding holding
        && expired.direction() == holding.direction()) {
      return new LaneCoordinator.Decision(
          new LaneCoordinator.Closing(
              holding.direction(),
              holding.waitingA(),
              holding.waitingB(),
              holding.inTunnel(),
              false),
          List.of(new LaneCoordinator.Red(holding.direction())));
    }
    return unchanged(state);
  }

  static LaneCoordinator.Decision onClearanceExpired(
      LaneCoordinator.State state, LaneCoordinator.ClearanceExpired expired) {
    if (state instanceof LaneCoordinator.Clearance clearance
        && expired.direction() == clearance.nextDirection()) {
      return new LaneCoordinator.Decision(
          new LaneCoordinator.Opening(
              clearance.nextDirection(), clearance.waitingA(), clearance.waitingB(), false),
          List.of(new LaneCoordinator.Green(clearance.nextDirection())));
    }
    return unchanged(state);
  }

  static LaneCoordinator.Decision startClearance(LaneCoordinator.Closing closing) {
    LaneCoordinator.Direction nextDirection = nextDirection(closing);
    return new LaneCoordinator.Decision(
        new LaneCoordinator.Clearance(
            closing.direction(), nextDirection, closing.waitingA(), closing.waitingB()),
        List.of(new LaneCoordinator.StartClearance(nextDirection)));
  }

  private static LaneCoordinator.Decision afterRedConfirmation(LaneCoordinator.Closing closing) {
    LaneCoordinator.Closing updated =
        new LaneCoordinator.Closing(
            closing.direction(), closing.waitingA(), closing.waitingB(), closing.inTunnel(), true);
    if (updated.inTunnel() == 0) {
      return startClearance(updated);
    }
    return new LaneCoordinator.Decision(updated, List.of());
  }

  // A direction always waits here: Closing is entered only from Holding, which needs an opposite
  // request, and that direction cannot enter while the light is not its own (SPEC.md 3.3).
  private static LaneCoordinator.Direction nextDirection(LaneCoordinator.Closing closing) {
    boolean waitingA = closing.waitingA() > 0;
    boolean waitingB = closing.waitingB() > 0;
    if (waitingA && waitingB) {
      return closing.direction().opposite();
    }
    return waitingA ? LaneCoordinator.Direction.A : LaneCoordinator.Direction.B;
  }

  private static LaneCoordinator.Decision unchanged(LaneCoordinator.State state) {
    return new LaneCoordinator.Decision(state, List.of());
  }
}
