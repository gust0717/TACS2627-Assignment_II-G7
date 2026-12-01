package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

// Verifies: T13
class LaneCoordinatorTest {

  @Test
  void firstRequestOpensTheRequestedDirection() {
    for (LaneCoordinator.Direction direction : LaneCoordinator.Direction.values()) {
      LaneCoordinator.Decision decision =
          LaneCoordinator.onFirstRequest(new LaneCoordinator.Request(direction));

      assertEquals(
          new LaneCoordinator.Opening(direction),
          decision.state(),
          "the coordinator opens the requested direction");
    }
  }

  @Test
  void firstRequestCommandsGreenAtTheRequestedEnd() {
    for (LaneCoordinator.Direction direction : LaneCoordinator.Direction.values()) {
      LaneCoordinator.Decision decision =
          LaneCoordinator.onFirstRequest(new LaneCoordinator.Request(direction));

      assertEquals(
          new LaneCoordinator.Green(direction),
          decision.action(),
          "the green command targets the requested direction");
    }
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
