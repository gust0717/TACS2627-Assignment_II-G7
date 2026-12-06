# Project rules for AI agents

Read `SPEC.md` first, then `TEST.md`. They are the reference: if the code and the specification disagree, stop and say so, and do not change a property to make a test pass.

This is the controller of a single-lane tunnel with traffic lights at both ends (pool problem 7), in Java 21. Its design is in `SPEC.md`, section 3.

## Architecture

An actor model, hand-built on the JDK, inside a hexagonal boundary: the actors reach the world only through messages. The devices are adapters, simulated here, started with the system; the test driver plays the users from outside. Packages and their dependencies: `SPEC.md`, section 3.4.

- One component per active object: own thread, single bounded blocking inbox; the shared resource is owned by one coordinator component.
- The inbox, the thread loop, the timers and the stop flag are written once, in the actor runtime (`application.actor`, `SPEC.md` section 3.1.1): a library on the JDK only, which knows nothing of the project and no log format; it reports deliveries and crashes to an observer. Components extend its base actor.
- Each component has a decision function that only decides (no I/O, threads or clock); its thread does what was decided.
- `launcher` starts the system (times, device settings): it creates the actor system, spawns the components and gives each the ports it sends into.
- The controller uses only the real clock; the test driver gives a speed factor to run faster: `launcher` shortens the times it gives, and the event log puts its times back in real-system time.
- Every message is logged with its time, in the format of the expected logs. A message type's `toString()` prints it in that format (`Green(A)`), and an actor logs an action (`Out`) before sending it. The event log is the project's, built on the runtime's observer (`SPEC.md` section 3.1, D13).
- `scenarios/`: one Gherkin `.feature` file per scenario (the inputs) and its `*.expected.txt` (the outputs); Cucumber runs them all and calls tracecheck; do not reimplement the comparison, nor check order or times in Gherkin steps.
- Three kinds of tests only: unit, system and architecture (`TEST.md`, section 3.1).

## Conventions

- One small task at a time. Run `./mvnw spotless:apply`, then `./mvnw verify` (every test, the static checks and the coverage gate) before reporting a task as finished; report failures as they are. Do not format by hand.
- Every significant task gets an entry in `AGENT_LOG.md`, following its template (date and author included), in the same change as the task.
- Every agent change is reviewed with the code review checklist in `AGENT_LOG.md` before it is merged.
- Coverage stays at or above the gate (`TEST.md`, section 3.1): when it falls, add a test; never lower the thresholds or exclude code.
- A static-check finding (`TEST.md`, section 3.1) is fixed in the code. Never weaken or suppress a check to make the build pass; propose it with its reason and wait for approval.
- Every timing value is a named constant that matches SPEC.md or TEST.md.
- Test first: start from a failing scenario; implement just enough; refactor with all scenarios passing. Never edit an expected log to make a test pass.
- Expected logs come from SPEC.md and TEST.md, never from the program's output: written by the students, or drafted by a session that has not seen the code and reviewed by them. Propose changes; do not edit them unless asked.
- Every failure found by a test becomes a regression test.
- Traceability: `// Implements: P1` in code, `// Verifies: P1` in unit and architecture tests, tags (`@S1 @P1`) in feature files. Say which ids each change serves.
- Tests on threads keep wide margins; where events happen together, the expected log lists every order allowed.
- Design changes go into SPEC.md and TEST.md, not into new documents.

## Forbidden

- shared state between components other than the clock, the log and the stop flag
- unbounded queues
- sleeping or reading the clock in a decision function
- any library beyond the standard one and JUnit, without approval (pending: ArchUnit, AGENT_LOG.md entry 3; Cucumber and the JaCoCo plugin, entry 4; the Spotless, Checkstyle, PMD and SpotBugs plugins, entry 5)
- thread pools, executors, virtual threads or async tasks (one platform thread per actor)
- a `default` branch on a sealed message type
- catching `Exception` or `Throwable`, or catching any exception and ignoring it (`InterruptedException` only to end a wait, restoring the interrupt flag)
- locks or `synchronized` outside `application.actor`
