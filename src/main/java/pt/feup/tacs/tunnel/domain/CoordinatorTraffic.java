package pt.feup.tacs.tunnel.domain;

import java.util.List;

/** Decisions for entering and exiting the tunnel. */
// Implements: T19-T22, T27, T28
final class CoordinatorTraffic {

  private CoordinatorTraffic() {}

  static LaneCoordinator.Decision onEntered(
      LaneCoordinator.State state, LaneCoordinator.Entered entered) {
    return switch (state) {
      case LaneCoordinator.Active active
          when canEnter(
              active.direction(), active.waitingA(), active.waitingB(), entered.direction()) ->
          new LaneCoordinator.Decision(
              new LaneCoordinator.Active(
                  active.direction(),
                  decrementIf(
                      active.waitingA(), entered.direction() == LaneCoordinator.Direction.A),
                  decrementIf(
                      active.waitingB(), entered.direction() == LaneCoordinator.Direction.B),
                  Math.incrementExact(active.inTunnel())),
              List.of());
      case LaneCoordinator.Active ignored -> unchanged(state);
      case LaneCoordinator.Holding holding
          when canEnter(
              holding.direction(), holding.waitingA(), holding.waitingB(), entered.direction()) ->
          new LaneCoordinator.Decision(
              new LaneCoordinator.Holding(
                  holding.direction(),
                  decrementIf(
                      holding.waitingA(), entered.direction() == LaneCoordinator.Direction.A),
                  decrementIf(
                      holding.waitingB(), entered.direction() == LaneCoordinator.Direction.B),
                  Math.incrementExact(holding.inTunnel())),
              List.of());
      case LaneCoordinator.Holding ignored -> unchanged(state);
      case LaneCoordinator.Closing closing
          when !closing.redConfirmed()
              && canEnter(
                  closing.direction(),
                  closing.waitingA(),
                  closing.waitingB(),
                  entered.direction()) ->
          new LaneCoordinator.Decision(
              new LaneCoordinator.Closing(
                  closing.direction(),
                  decrementIf(
                      closing.waitingA(), entered.direction() == LaneCoordinator.Direction.A),
                  decrementIf(
                      closing.waitingB(), entered.direction() == LaneCoordinator.Direction.B),
                  Math.incrementExact(closing.inTunnel()),
                  false),
              List.of());
      case LaneCoordinator.Idle ignored -> unchanged(state);
      case LaneCoordinator.Opening ignored -> unchanged(state);
      case LaneCoordinator.Closing ignored -> unchanged(state);
      case LaneCoordinator.Clearance ignored -> unchanged(state);
    };
  }

  static LaneCoordinator.Decision onExited(
      LaneCoordinator.State state, LaneCoordinator.Exited exited) {
    return switch (state) {
      case LaneCoordinator.Active active
          when active.direction() == exited.direction() && active.inTunnel() > 0 ->
          new LaneCoordinator.Decision(
              new LaneCoordinator.Active(
                  active.direction(), active.waitingA(), active.waitingB(), active.inTunnel() - 1),
              List.of());
      case LaneCoordinator.Active ignored -> unchanged(state);
      case LaneCoordinator.Holding holding
          when holding.direction() == exited.direction() && holding.inTunnel() > 0 ->
          new LaneCoordinator.Decision(
              new LaneCoordinator.Holding(
                  holding.direction(),
                  holding.waitingA(),
                  holding.waitingB(),
                  holding.inTunnel() - 1),
              List.of());
      case LaneCoordinator.Holding ignored -> unchanged(state);
      case LaneCoordinator.Closing closing
          when closing.direction() == exited.direction() && closing.inTunnel() > 0 ->
          afterClosingExit(closing);
      case LaneCoordinator.Idle ignored -> unchanged(state);
      case LaneCoordinator.Opening ignored -> unchanged(state);
      case LaneCoordinator.Closing ignored -> unchanged(state);
      case LaneCoordinator.Clearance ignored -> unchanged(state);
    };
  }

  private static boolean canEnter(
      LaneCoordinator.Direction activeDirection,
      int waitingA,
      int waitingB,
      LaneCoordinator.Direction enteringDirection) {
    int waiting = enteringDirection == LaneCoordinator.Direction.A ? waitingA : waitingB;
    return enteringDirection == activeDirection && waiting > 0;
  }

  private static LaneCoordinator.Decision afterClosingExit(LaneCoordinator.Closing closing) {
    LaneCoordinator.Closing updated =
        new LaneCoordinator.Closing(
            closing.direction(),
            closing.waitingA(),
            closing.waitingB(),
            closing.inTunnel() - 1,
            closing.redConfirmed());
    if (updated.inTunnel() == 0 && updated.redConfirmed()) {
      return CoordinatorHandoff.startClearance(updated);
    }
    return new LaneCoordinator.Decision(updated, List.of());
  }

  private static int decrementIf(int count, boolean condition) {
    return condition ? count - 1 : count;
  }

  private static LaneCoordinator.Decision unchanged(LaneCoordinator.State state) {
    return new LaneCoordinator.Decision(state, List.of());
  }
}
