---
name: add-scenario
description: Test first, step 1. Adds the next scenario of TEST.md (a feature file and its expected log), runs the tests, and checks that the new scenario fails for the right reason. Use it before implementing any new behaviour. It never changes the controller's code. Adapted from the airlock example.
---

# Add the next scenario, and see it fail

You are doing step 1 of the test-first cycle (TEST.md; AGENTS.md). Your job
ends when the new scenario exists and fails for the right reason. Do not
implement anything.

## Steps

1. Read TEST.md, section 2, and find the first scenario in the table that
   has no feature file in `scenarios/` yet, unless the user named one.
2. Write `scenarios/<name>.feature` from the "Inputs" column, with the step
   vocabulary of TEST.md 3.3 and the tags of its ids (`@S1 @P1`). Separate
   ordered inputs by `EVENT_SEPARATION`, and wait after the last one.
3. Have `scenarios/<name>.expected.txt` written with the
   `derive-expected-log` skill, in a session that has not seen the code.
4. Run the one command, `./mvnw verify` (JDK 21).
5. Check that the new scenario fails, and read why:
   - it should fail because the behaviour is missing (a line missing or out
     of order, a bound not met, P1 or P2 broken);
   - if a step is undefined or the file cannot be read, fix the feature file
     or the steps, not the expected log, and run again;
   - if it passes, say so: either the behaviour already exists, or the
     scenario does not check what TEST.md says. Do not weaken it.
6. Stop, and report: the files, the command and its result, and the first
   difference that tracecheck reported.

## Never

- Change the controller's code, the state machines, or another scenario.
- Copy an actual log (`target/scenarios/*.actual.txt`) into an expected log.
- Change an expected log so that a test passes.
