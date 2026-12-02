@S3 @A1 @A2 @P1 @P2
Feature: S3 Closing-order boundary
  A vehicle enters while A is green and B requests. In one run the lane becomes empty before
  A's red acknowledgement, in the other after it; B turns green only after the exit, the red
  acknowledgement and the all-red interval, either way (TEST.md section 2).

  Scenario: the lane empties before the red acknowledgement
    Given the system is started
    When driver A arrives
    And the light at A turns green
    And the system waits EVENT_SEPARATION
    And a vehicle enters from A
    And the system waits EVENT_SEPARATION
    And driver B arrives
    And the system waits OPPOSITE_REQUEST_HOLD - EVENT_SEPARATION
    And a vehicle from A exits
    And the system waits MAX_HANDOFF_DELAY + ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY + EVENT_SEPARATION
    Then P1 holds
    And P2 holds
    And the log matches the expected log

  Scenario: the lane empties after the red acknowledgement
    Given the system is started
    When driver A arrives
    And the light at A turns green
    And the system waits EVENT_SEPARATION
    And a vehicle enters from A
    And the system waits EVENT_SEPARATION
    And driver B arrives
    And the system waits OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION
    And a vehicle from A exits
    And the system waits ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY + EVENT_SEPARATION
    Then P1 holds
    And P2 holds
    And the log matches the expected log
