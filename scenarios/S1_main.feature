@S1 @J1 @J2 @A1 @A2 @P1 @P2
Feature: S1 Main direction handoff
  A's first vehicle gets green; a second A vehicle requests after that acknowledgement and both
  enter. B requests while both are inside; A remains green for the hold interval, then turns red.
  B stays red until both A vehicles exit, the red acknowledgement arrives and the all-red interval
  ends. B then turns green and its vehicle enters and exits (TEST.md section 2).

  Scenario: two vehicles from A, then one from B
    Given the system is started
    When driver A arrives
    And the light at A turns green
    And the system waits EVENT_SEPARATION
    And driver A arrives
    And the system waits EVENT_SEPARATION
    And a vehicle enters from A
    And the system waits EVENT_SEPARATION
    And a vehicle enters from A
    And the system waits EVENT_SEPARATION
    And driver B arrives
    And the system waits OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION - EVENT_SEPARATION
    And a vehicle from A exits
    And the system waits EVENT_SEPARATION
    And a vehicle from A exits
    And the system waits ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY + EVENT_SEPARATION
    And a vehicle enters from B
    And the system waits EVENT_SEPARATION
    And a vehicle from B exits
    And the system waits EVENT_SEPARATION
    Then P1 holds
    And P2 holds
    And the log matches the expected log
