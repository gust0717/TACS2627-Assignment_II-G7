@S2 @J2 @A2 @P1 @P2
Feature: S2 Competing initial requests
  A and B request while the lane is idle; whichever request reaches the coordinator first is
  served first, then the other direction. No vehicle enters, so both requests stay latched; the
  run stops after the second green, before its hold expires. Each run must match one of the two
  allowed traces (TEST.md section 2).

  Scenario Outline: run <run>, driver <first> sent first
    Given the system is started
    When drivers <first> and <second> arrive together
    And the system waits OPPOSITE_REQUEST_HOLD + ALL_RED_CLEARANCE + EVENT_SEPARATION + EVENT_SEPARATION
    Then P1 holds
    And P2 holds
    And the log matches the expected log

    Examples:
      | run | first | second |
      | 1   | A     | B      |
      | 2   | B     | A      |
      | 3   | A     | B      |
      | 4   | B     | A      |
      | 5   | A     | B      |
      | 6   | B     | A      |
      | 7   | A     | B      |
      | 8   | B     | A      |
      | 9   | A     | B      |
      | 10  | B     | A      |
