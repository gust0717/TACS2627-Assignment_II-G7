package pt.feup.tacs.tunnel.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LaneCoordinatorValidationTest {

  @Test
  void rejectsNegativeVehicleCounts() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new LaneCoordinator.Active(LaneCoordinator.Direction.A, -1, 0, 0),
        "vehicle counts cannot be negative");
  }
}
