package pt.feup.tacs.tunnel.domain;

import java.util.List;
import java.util.Objects;

/** Decisions for requests and green acknowledgements. */
// Implements: T13-T18, T26
final class CoordinatorRequests {

  private CoordinatorRequests() {}

  static LaneCoordinator.Decision onRequest(
      LaneCoordinator.State state, LaneCoordinator.Request request) {
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(request, "request");
    return switch (state) {
      case LaneCoordinator.Idle ignored -> LaneCoordinator.onFirstRequest(request);
      case LaneCoordinator.Opening opening -> onOpeningRequest(opening, request);
      case LaneCoordinator.Active active -> onActiveRequest(active, request);
      case LaneCoordinator.Holding holding ->
          new LaneCoordinator.Decision(addRequest(holding, request.direction()), List.of());
      case LaneCoordinator.Closing closing ->
          new LaneCoordinator.Decision(addRequest(closing, request.direction()), List.of());
      case LaneCoordinator.Clearance clearance ->
          new LaneCoordinator.Decision(addRequest(clearance, request.direction()), List.of());
    };
  }

  static LaneCoordinator.Decision onGreenConfirmed(LaneCoordinator.Opening opening) {
    Objects.requireNonNull(opening, "opening");
    LaneCoordinator.Direction opposite = opening.direction().opposite();
    if (opening.waiting(opposite) > 0) {
      return new LaneCoordinator.Decision(
          new LaneCoordinator.Holding(
              opening.direction(), opening.waitingA(), opening.waitingB(), 0),
          opening.holdStarted()
              ? List.of()
              : List.of(new LaneCoordinator.StartHold(opening.direction())));
    }
    return new LaneCoordinator.Decision(
        new LaneCoordinator.Active(opening.direction(), opening.waitingA(), opening.waitingB(), 0),
        List.of());
  }

  private static LaneCoordinator.Decision onOpeningRequest(
      LaneCoordinator.Opening opening, LaneCoordinator.Request request) {
    boolean startsHold =
        request.direction() == opening.direction().opposite()
            && !opening.holdStarted()
            && opening.waiting(request.direction()) == 0;
    return new LaneCoordinator.Decision(
        opening.withRequest(request.direction(), startsHold),
        startsHold ? List.of(new LaneCoordinator.StartHold(opening.direction())) : List.of());
  }

  private static LaneCoordinator.Decision onActiveRequest(
      LaneCoordinator.Active active, LaneCoordinator.Request request) {
    int waitingA =
        incrementIf(active.waitingA(), request.direction() == LaneCoordinator.Direction.A);
    int waitingB =
        incrementIf(active.waitingB(), request.direction() == LaneCoordinator.Direction.B);
    if (request.direction() == active.direction().opposite()) {
      return new LaneCoordinator.Decision(
          new LaneCoordinator.Holding(active.direction(), waitingA, waitingB, active.inTunnel()),
          List.of(new LaneCoordinator.StartHold(active.direction())));
    }
    return new LaneCoordinator.Decision(
        new LaneCoordinator.Active(active.direction(), waitingA, waitingB, active.inTunnel()),
        List.of());
  }

  private static LaneCoordinator.Holding addRequest(
      LaneCoordinator.Holding state, LaneCoordinator.Direction direction) {
    return new LaneCoordinator.Holding(
        state.direction(),
        incrementIf(state.waitingA(), direction == LaneCoordinator.Direction.A),
        incrementIf(state.waitingB(), direction == LaneCoordinator.Direction.B),
        state.inTunnel());
  }

  private static LaneCoordinator.Closing addRequest(
      LaneCoordinator.Closing state, LaneCoordinator.Direction direction) {
    return new LaneCoordinator.Closing(
        state.direction(),
        incrementIf(state.waitingA(), direction == LaneCoordinator.Direction.A),
        incrementIf(state.waitingB(), direction == LaneCoordinator.Direction.B),
        state.inTunnel(),
        state.redConfirmed());
  }

  private static LaneCoordinator.Clearance addRequest(
      LaneCoordinator.Clearance state, LaneCoordinator.Direction direction) {
    int waitingA = incrementIf(state.waitingA(), direction == LaneCoordinator.Direction.A);
    int waitingB = incrementIf(state.waitingB(), direction == LaneCoordinator.Direction.B);
    boolean bothWait = waitingA > 0 && waitingB > 0;
    LaneCoordinator.Direction next =
        bothWait
            ? state.direction().opposite()
            : waitingA > 0 ? LaneCoordinator.Direction.A : LaneCoordinator.Direction.B;
    return new LaneCoordinator.Clearance(state.direction(), next, waitingA, waitingB);
  }

  private static int incrementIf(int count, boolean condition) {
    return condition ? Math.incrementExact(count) : count;
  }
}
