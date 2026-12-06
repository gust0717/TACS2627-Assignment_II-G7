# Single-lane tunnel: test plan

> Follows the airlock worked example. Ids refer to SPEC.md.

## 1. Criteria

The tests are adequate when:

1. **Coverage.** Every journey, alternative/exception flow and state machine transition is exercised (model coverage, counted with the transition ids in section 2). Code coverage (section 3.1) adds to it, never replaces it.
2. **Requirements verification.** Every property is challenged by at least one scenario; logs match the expected logs, time bounds included; expected logs are written from the specification, never from the program's output.
3. **Design conformance.** Each decision function is reviewed against its state machine, including ignored and latched events.
4. **Concurrency.** Scenarios with races run several times and every run matches an allowed outcome.

Model coverage includes transitions T1–T30 in SPEC.md 3.3, including the
ignored red-entry and unmatched-exit events, and the actor-crash path E1. P1
is checked over the whole log, not only between expected-log lines. P2 is
challenged with an opposite-direction request while vehicles are still in the
tunnel.

**Limitations.** The system tests use simulated devices and drivers; they
cannot establish real sensor or actuator reliability. Bounded response is
verified only under the assumptions in SPEC.md 2.4; in particular, no scenario
acknowledges a green after its hold has expired, which would leave the
coordinator waiting for ever (SPEC.md 3.3, limitation). Actor crashes are covered
by the actor-runtime unit tests and cause every system scenario to fail if a
`Crash` line appears (section 2, why E1 has no scenario).

## 2. Test scenarios

| # | Scenario | What happens | Inputs | Expected log | New transitions |
|---|---|---|---|---|---|
| S1 | Main direction handoff | A's first vehicle gets green; a second A vehicle requests after that acknowledgement and both enter. B requests while both are inside; A remains green for the hold interval, then turns red. B stays red until both A vehicles exit, the red acknowledgement arrives, and the all-red interval ends. B then turns green and its vehicle enters and exits. | `Arrive(A)`; wait for its green acknowledgement; `Arrive(A)`; `Enter(A)` twice; `Arrive(B)`; wait `OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION - EVENT_SEPARATION`; `Exit(A)` twice, so that both are within `MAX_CROSSING_TIME` of the red command (SPEC.md 2.4); wait `ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY + EVENT_SEPARATION`; `Enter(B)`; `Exit(B)`. Each input is followed by `EVENT_SEPARATION` (section 3.3). | Complete protocol trace: both A requests and entries, B request, `HoldExpired(A)` after 30 s, `Red(A)` and its acknowledgement, both A exits, `ClearanceExpired(B)` after the lane is empty and red is confirmed, then `Green(B)` and its acknowledgement, followed by B entry and exit. Label B's `Request`; require `Red(A)` no earlier than 30 s after it, and bound `Out(DeviceB, Green(B))` by 120 s after it. No gap may hide a light or occupancy message. | T1–T8, T10–T12, T13, T15, T17–T19, T21, T23, T25, T29–T30; J1, J2, A1, A2, P1, P2 |
| S2 | Competing initial requests | A and B request while the lane is idle; whichever request reaches the coordinator first is served first, then the other direction. No vehicle enters, so both requests stay latched; the run stops after the second green, before its hold expires. Run 10 times, A's input sent first in half the runs and B's in the other half. | Drivers A and B arrive together; wait `OPPOSITE_REQUEST_HOLD + ALL_RED_CLEARANCE + EVENT_SEPARATION + EVENT_SEPARATION`, then stop. | One of two allowed traces, mirror images: A's green handoff then B's, or B's then A's, ending with the second green's acknowledgement. Label each request; require the first direction's `HoldExpired` no earlier than 30 s after the opposing request and bound the second end's actual green output by 120 s after its request. The second green follows the first direction's red acknowledgement and the 5 s all-red interval. Interleavings of the two racing chains are allowed with `...`. | T13–T16 (or T15 then T18, when the second request reaches the coordinator after the first green acknowledgement), T24, T29–T30; J2, A2, P1, P2 |
| S3 | Closing-order boundary | A car enters while A is green; B requests. Check that the lane becomes empty before the red acknowledgement in one run (in fact before the red command: T21 while holding, then T24) and after it in another (T23, then T25). Unit tests also deliver the final exit after the red command but before its acknowledgement, an entry during closing, and requests from either direction while closing. | In both runs, `Arrive(A)`; wait for its green acknowledgement; `Enter(A)`; `Arrive(B)`. In one run, wait `OPPOSITE_REQUEST_HOLD - EVENT_SEPARATION`; `Exit(A)`; wait `MAX_HANDOFF_DELAY + ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY + EVENT_SEPARATION`. In the other, wait `OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION`; `Exit(A)`; wait `ALL_RED_CLEARANCE + MAX_HANDOFF_DELAY + EVENT_SEPARATION`. | Both complete traces require B green only after the A exit, red acknowledgement and 5 s all-red interval. Label B's request; require `Red(A)` no earlier than 30 s after it and bound `Out(DeviceB, Green(B))` by 120 s. | T18, T21, T23–T25, T29–T30 in the system runs; T20, T22, T26 in unit tests; A1, A2, P1, P2 |
| S4 | Inputs that must be ignored | Attempt an entry while its light is red and report an exit when the lane is empty; neither changes the lane allocation or lights. | `Enter(A)` while red; `Exit(A)` with no preceding entry. | The input deliveries appear, but there is no forwarded `Entered(A)` for the red entry, no green output, and no lane transition caused by the unmatched exit. Unit tests also verify that the decision state remains unchanged. | T9, T27, T28 (unit); P1 |

**E1 has no scenario.** An actor crash is a guarantee of the actor runtime
(SPEC.md 3.1.1, D3, D9), not tunnel behaviour, so it is tested where it lives:
the runtime's unit tests cover an exception and an interrupt in an actor, the
crash reported before the run stops, and a failing observer. A scenario
reaches the system only through `launcher`'s ports, and no valid driver input
crashes an actor (T9 and T27 ignore the invalid ones); provoking one would need
a fault hook in production code, used only by the tests, whereas the system
tests use the system only as its users do, through `launcher` (section 3.1).
After a crash the SPEC defines no controller reaction (SPEC.md 2.4 exclusions,
D16), only that the run stops. Every scenario still fails on a `Crash` line
(section 3.1).

## 3. Test implementation

### 3.1 Test architecture

Three kinds of tests. One command, `./mvnw verify`, runs them, the static checks and the coverage gate. CI runs the same gate on every pull request ready for review and on `main` (see README). No mocks, mutation or performance tests.

| Kind | Target | What it verifies | Tool | Serves |
|---|---|---|---|---|
| Unit | every class on its own | decision functions: every transition (T ids) and every ignored event, as a table (state, message → state, actions); actor runtime: every guarantee of SPEC.md section 3.1.1 | JUnit 5 | criteria 1, 3 |
| System | the whole system, started by `launcher` on real threads with shortened times (section 3.4) | each scenario of section 2: actual log against expected log; properties over the whole log; races run several times | Cucumber, tracecheck | criteria 1, 2, 4 |
| Architecture | the compiled main classes | the dependencies of SPEC.md Table 5; the Forbidden constructs of AGENTS.md visible in the classes | ArchUnit | D3, D4, D5, D9 |

#### Unit tests

Each domain decision function has a table-driven unit test for every transition
and ignored event in SPEC.md 3.3, including T20, T26 and T28 with directly
supplied messages. T16 covers both an opposite request received during
opening and an already-queued opposite direction whose fresh hold begins at
the green acknowledgement. The event-log adapter is tested for delivery, output,
crash, elapsed-time scaling and thread-safe recording. The actor runtime is
tested as a library (SPEC.md D9), with small test actors on real threads and
no tunnel type: each guarantee of SPEC.md section 3.1.1 has a test. The tests
see a run through a recording `ActorObserver` of their own; its contract has a
test for each part: every delivery reported, an expired timer's included, on
the actor's thread, before `onMessage`; a crash reported before the run stops;
an exception from the observer counted as a crash. A thread may be late by up
to `SLACK` (500 ms, tracecheck's default slack), never early.

Launcher tests feed scripted input to `Main` and verify command dispatch,
invalid-input handling, and shutdown/log writing on `quit` or end-of-file.

Coverage gate: JaCoCo, with one report for unit and system tests; the build fails below 90% line or 90% branch coverage over the whole project. When coverage falls, add a test; never lower the thresholds or exclude code.

#### System tests

One feature file per scenario in `scenarios/`, next to its expected log, tagged with its ids (`@S1 @P1`, in place of `// Verifies:`). Gherkin gives the inputs: `Given` starts the system, `When` and `And` are user inputs and the passing of time, in real-system time. `Then` steps check properties over the whole log, since a `...` can hide a forbidden message; the last `Then` has tracecheck compare the logs, so no step checks order or times itself. A `Crash` line (SPEC.md section 3.1, the event log) fails every scenario, whatever its expected log. A race is a `Scenario Outline` over run numbers; every run must match an allowed outcome.

One suite runs every feature file, one after another, never in parallel, so that they do not delay each other's threads. System tests use the system only through `launcher` and the messages; no main class uses a test class. tracecheck needs Python 3.8 or later (`python3`, or `python` or `py` where `python3` is missing).

**Evidence that the system tests test something.** Two bugs were put in the controller on purpose, one at a time, and the scenarios run against each (AGENT_LOG.md entry 21): with no all-red interval (the clearance timer set to 0), P1 failed in S1, in every run of S2 and in S3; with the clearance started at the red acknowledgement whatever the vehicles inside, P1 failed in exactly the runs with vehicles inside at that moment, S1 and S3's second run. Repeat this after any change to the tests' infrastructure.

#### Architecture tests

One rule per row of SPEC.md Table 5, on the project's own packages (the JDK is limited only by the rules below), with `application` matched without its subpackages; the runtime uses no class of the project (SPEC.md D9). Also: `domain` uses only the JDK's language, collection and time types: no threads, queues, clock, logging or I/O (SPEC.md Table 5); no threads, locks, `synchronized` methods or `wait`/`notify` outside `application.actor`; no executors, virtual threads or `CompletableFuture`; no unbounded queue is created: an actor's inbox is its only queue, and timers are its wait time (SPEC.md D11); no catch of `Exception`. `synchronized` blocks, ignored exceptions and catches of `Throwable` are left to the static checks below; a `default` branch on a sealed type, which none of the chosen tools checks out of the box, is left to review.

#### Static checks

Not a kind of test: they read the code, they do not run it. `./mvnw verify` runs them, and any finding fails the build.

| Concern | Tool |
|---|---|
| Compiler warnings | javac, `-Xlint:all -Werror` (as in the airlock example) |
| Formatting | Spotless, with google-java-format |
| Linting | Checkstyle, PMD |
| Bug patterns | SpotBugs |

Guidelines:

- Each tool runs its standard rules. A rule is turned off only where it contradicts SPEC.md or AGENTS.md, in the tool's configuration (never in the code), with its reason, and approved by the students.
- Tools may overlap: a defect reported twice is fixed once. A linter never checks layout, which belongs to the formatter.
- The Forbidden constructs of AGENTS.md that ArchUnit cannot see are checked here where a tool can.
- When a check fails, fix the code; never weaken a check to make the build pass.

### 3.2 The fake environment

Each end has a simulated device actor that accepts test-driver inputs and
reports detector events to its end controller. It tracks the number of
waiting vehicles, applies red/green commands, and acknowledges the changed
signal. The test driver uses only ports exposed by `launcher`; it does not
call an actor or adapter directly. The devices start with both lights red.
Drivers in valid scenarios obey red; S4 deliberately sends the red-entry
input to verify that the simulated detector does not report it as an entry.
Unit tests exercise coordinator transitions T20, T22, T26 and T28 with
directly supplied messages, including invalid entry messages
that a correctly wired device cannot produce.

### 3.3 Feature files and expected logs

Use one feature and one expected log per scenario, named
`S1_main.feature` / `S1_main.expected.txt`, etc. Features use the tags from
SPEC.md: for example `@S1 @J1 @J2 @A1 @A2 @P1 @P2`. The step vocabulary
(`When` and `And` are interchangeable; `A` may be `B`):

- `Given the system is started` — starts the whole system through `launcher`
  at `SPEED_FACTOR`; its log is written to
  `target/scenarios/<name>-L<line>.actual.txt`, where `<line>` is the line of
  the scenario or outline row, so that each run of a race keeps its own log,
  and tracecheck's verdict (with the alternative matched) next to it, in
  `<name>-L<line>.tracecheck.txt`.
- `When driver A arrives` — the input `Arrive(A)` at device A.
- `When drivers A and B arrive together` — `Arrive(A)` then `Arrive(B)`, with
  no wait between them, so their requests race to the coordinator.
- `When a vehicle enters from A` — the input `Enter(A)` at device A.
- `When a vehicle from A exits` — the input `Exit(A)` at device B, the
  destination end.
- `When the light at A turns green` — waits until device A's green output,
  `Out(DeviceA, Green(A))`, is logged after the last input; fails if it is not
  within `GREEN_RESPONSE_LIMIT`.
- `When the system waits <duration>` — a sum or difference of the named times
  `OPPOSITE_REQUEST_HOLD`, `MAX_CROSSING_TIME`, `ALL_RED_CLEARANCE`,
  `MAX_HANDOFF_DELAY`, `GREEN_RESPONSE_LIMIT`, `EVENT_SEPARATION` and literal
  times (`5 s`, `500 ms`), in real-system time, for example
  `OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME - EVENT_SEPARATION`.
- `Then P1 holds` / `Then P2 holds` — the first `Then` stops the system and
  writes its log; each checks its property over the whole log.
- `Then the log matches the expected log` — no `Crash` line, then tracecheck.

Each input is followed by a wait of at least `EVENT_SEPARATION` before the
next one, unless the scenario races them on purpose, so that the chains of
hops caused by two inputs do not interleave (SPEC.md Table 4b). The last
input is followed by a wait too, so that its chain is logged before the stop.
Steps provide inputs and check properties over the entire log; they do not
check message order or timestamps. The final step calls tracecheck.

**Whole-log checks.** They read the devices' lines, which stand for the real
lights and detectors (SPEC.md Table 4b), so a gap (`...`) in an expected log
cannot hide a violation.

- P1: no `Out(DeviceX, Green(X))` while the other light is green. Once the
  other end has been green, a green output at X also needs no vehicle of the
  other direction inside (its entries, `Out(DeviceY, Entered(Y))`, minus its
  exits, `Out(DeviceX, Exited(Y))`) and at least `ALL_RED_CLEARANCE` since the
  later of the other light's red output and the exit that emptied the lane.
- P2: each `In(Lane, Request(X))` received while light X is red is followed by
  `Out(DeviceX, Green(X))` within `GREEN_RESPONSE_LIMIT` plus `SLACK`; a request
  whose bound ends after the log does not count, as the run stopped first.

The checks have unit tests, with a log that breaks each part of them. Expected
logs list every required message in order, and use `...` only for intervals
whose contents are not part of the property. Label a coordinator request such as `tB: In(Lane, Request(B))`. Require
`Out(DeviceA, Red(A)) after 30000 of tB`, and require the matching device
output `Out(DeviceB, Green(B)) within 120000 of tB` (plus tracecheck's
slack). The clearance expiry follows the later of the empty-lane and red
acknowledgement events by at least 5 000 ms; the new green output follows
that expiry within 25 000 ms. The tracecheck syntax and matching rules are
documented in [tracecheck/README.md](tracecheck/README.md).

### 3.4 Testing on real threads

`SPEED_FACTOR = 10`; `EVENT_SEPARATION = 5 s` is the minimum separation for
ordered inputs that do not need to race. `launcher` divides controller timers
and scenario waits by `SPEED_FACTOR`, and the event log multiplies elapsed
times back to real-system milliseconds (SPEC.md D8). The controller timers
`OPPOSITE_REQUEST_HOLD` and `ALL_RED_CLEARANCE` are shortened. The
environmental bound `MAX_CROSSING_TIME` and the response bounds
`MAX_HANDOFF_DELAY` and `GREEN_RESPONSE_LIMIT` remain real-system values.
`SLACK = 500 ms`, tracecheck's default, is the maximum
lateness allowed in expected-log bounds. Because the event log scales
thread-lateness back by `SPEED_FACTOR`, do not increase the speed beyond what
this slack can tolerate. Separate ordered inputs by `EVENT_SEPARATION` where
that gap is needed; race scenarios instead enumerate each allowed order and
run repeatedly. The suite remains sequential so one scenario cannot delay
another.
