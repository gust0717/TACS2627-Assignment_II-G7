@S4 @P1
Feature: S4 Inputs that must be ignored
  An entry is attempted while its light is red, and an exit is reported when the lane is empty;
  neither changes the lane allocation or the lights (TEST.md section 2).

  Scenario: an entry at red and an exit from an empty lane
    Given the system is started
    When a vehicle enters from A
    And the system waits EVENT_SEPARATION
    And a vehicle from A exits
    And the system waits EVENT_SEPARATION
    Then P1 holds
    And the log matches the expected log
