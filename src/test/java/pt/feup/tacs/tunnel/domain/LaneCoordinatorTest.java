package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

// Verifies: T13, T14, T15, T16
class LaneCoordinatorTest {

  @Test
  void firstRequestOpensTheRequestedDirection() {
    LaneCoordinator.Decision decision =
        LaneCoordinator.onFirstRequest(new LaneCoordinator.Request(LaneCoordinator.Direction.A));

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 0, false),
            List.of(new LaneCoordinator.Green(LaneCoordinator.Direction.A))),
        decision,
        "the first request is counted and opens its direction");
  }

  @Test
  void firstRequestAtBOpensB() {
    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Opening(LaneCoordinator.Direction.B, 0, 1, false),
            List.of(new LaneCoordinator.Green(LaneCoordinator.Direction.B))),
        LaneCoordinator.onFirstRequest(new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
        "the first request at B is counted and opens B");
  }

  @Test
  void oppositeRequestStartsHoldOnceWhileOpening() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 0, false);

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 1, true),
            List.of(new LaneCoordinator.StartHold(LaneCoordinator.Direction.A))),
        LaneCoordinator.onRequest(
            opening, new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
        "the first opposite request is counted and starts the active direction's hold");
  }

  @Test
  void laterOpeningRequestsAreCountedWithoutRestartingHold() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 1, true);

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 2, 1, true), List.of()),
        LaneCoordinator.onRequest(
            opening, new LaneCoordinator.Request(LaneCoordinator.Direction.A)),
        "later requests are counted without starting another hold");
  }

  @Test
  void laterOppositeRequestDoesNotRestartHold() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 1, true);

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 2, true), List.of()),
        LaneCoordinator.onRequest(
            opening, new LaneCoordinator.Request(LaneCoordinator.Direction.B)),
        "subsequent opposite requests are counted without restarting the hold timer");
  }

  @Test
  void greenAcknowledgementWithoutOppositeRequestsMakesDirectionActive() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 0, false);

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Active(LaneCoordinator.Direction.A, 1, 0, 0), List.of()),
        LaneCoordinator.onGreenConfirmed(opening),
        "green acknowledgement activates the requested direction when no opposite request waits");
  }

  @Test
  void greenAcknowledgementWithOppositeRequestsKeepsDirectionInHolding() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.A, 1, 1, true);

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Holding(LaneCoordinator.Direction.A, 1, 1, 0), List.of()),
        LaneCoordinator.onGreenConfirmed(opening),
        "green acknowledgement preserves the running hold when the opposite direction waits");
  }

  @Test
  void greenAcknowledgementAtBMakesBActiveWhenAIsNotWaiting() {
    LaneCoordinator.Opening opening =
        new LaneCoordinator.Opening(LaneCoordinator.Direction.B, 0, 1, false);

    assertEquals(
        new LaneCoordinator.Decision(
            new LaneCoordinator.Active(LaneCoordinator.Direction.B, 0, 1, 0), List.of()),
        LaneCoordinator.onGreenConfirmed(opening),
        "green acknowledgement activates B when A is not waiting");
  }

  @Test
  void requestUsesExpectedLogForm() {
    assertEquals(
        "Request(A)",
        new LaneCoordinator.Request(LaneCoordinator.Direction.A).toString(),
        "requests use the event-log message form");
  }

  @Test
  void greenUsesExpectedLogForm() {
    assertEquals(
        "Green(A)",
        new LaneCoordinator.Green(LaneCoordinator.Direction.A).toString(),
        "green commands use the event-log message form");
  }
}
