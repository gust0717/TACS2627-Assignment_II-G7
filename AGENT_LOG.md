# Agent log

One entry per significant task. Each student records at least two agent changes they rejected or corrected.

## Template

- **Date / author:**
- **Tool and model:**
- **Goal:**
- **Context given:**
- **Prompt (summary):**
- **Accepted:**
- **Wrong, and how it was noticed:**
- **Skill used (if any):**

## Code review checklist

Every change an agent makes is reviewed with this list before it is merged (assignment section 6).

- [ ] Each decision function matches its state machine in SPEC.md 3.3, transition by transition, and ignores every other message
- [ ] Timing edge cases: `>` or `>=`, and no input or stop placed on a time bound or within `SLACK` of an event
- [ ] A late or unexpected message is ignored in every state
- [ ] The opposite green is commanded only after the lane is empty, the red is acknowledged and `ALL_RED_CLEARANCE` has passed (P1)
- [ ] Every timer is cancelled, or its expiry ignored, when its state is left
- [ ] No exception swallowed, no catch of `Exception` or `Throwable`; `InterruptedException` restores the interrupt flag
- [ ] No unbounded queues, and no shared state between components other than the clock, the log and the stop flag
- [ ] No sleep or clock in a decision function, and no locks or `synchronized` outside `application.actor`
- [ ] Every `switch` on a sealed message is exhaustive, with no `default`
- [ ] Every timing value is a named constant that matches SPEC.md or TEST.md
- [ ] The change cites the ids it serves, and no expected log was edited to make a test pass
- [ ] `./mvnw verify` passes, and the change has its entry in this log

## Entries

### 1. Repository skeleton
- **Date / author:** 2026-11-12, Gustavo Oliveira
- **Tool and model:** Claude Code, claude-sonnet-5-5
- **Goal:** create the initial structure (SPEC, TEST, AGENTS, README, logs), following the airlock worked example.
- **Context given:** the assignment PDF, the kickoff slides, the airlock repository.
- **Copied from airlock:** `tracecheck/` (unchanged); document structure of SPEC.md, TEST.md and AGENTS.md.

### 2. AGENTS.md for the tunnel (Java 21)
- **Date / author:** 2026-11-14, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** fill the TODOs of AGENTS.md for pool problem 7 in Java 21, keeping the template's structure.
- **Context given:** AGENTS.md, SPEC.md and TEST.md templates, the assignment PDF (sections 4, 6, 7), the airlock AGENTS.md, the aihero.dev AGENTS.md guides.
- **Prompt (summary):** adapt the architecture, conventions and Forbidden list to an actor model inside a hexagonal boundary, in Java 21.
- **Accepted:** actor model in a hexagonal boundary; a small kernel for inbox, loop, timers and run context; expected logs as independent oracles; tracecheck as the only comparison; the Java Forbidden constructs (executors and virtual threads, `default` on sealed message types, catching `Exception`/`Throwable` or ignoring exceptions, locks outside the kernel).
- **Wrong, and how it was noticed:** an independent review (Claude Opus 5.5) found the fake hardware placed outside the system (airlock starts it with the system), the expected-log rule split from assignment section 7, and no exception for `InterruptedException` at shutdown; corrected. Rejected: naming a build command before `pom.xml` exists, and adding a `CLAUDE.md` (Claude Code already reads AGENTS.md).
- **Skill used (if any):** none.

### 3. Foundational architecture (SPEC.md 3.4)
- **Date / author:** 2026-11-14, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** fill SPEC.md section 3.4 and Table 6 with the foundational architecture only, leaving the tunnel components to sections 3.1 to 3.3.
- **Context given:** AGENTS.md (pull request #2), SPEC.md, the assignment PDF, the airlock SPEC.md.
- **Prompt (summary):** specify an actor model inside a ports-and-adapters architecture: packages, their dependencies and the design decisions.
- **Accepted:** packages `launcher`, `adapters`, `application` (with `application.actor` and `application.port`) and `domain` under `pt.feup.tacs.tunnel`; ports as one-way bounded channels; one actor runtime in `application.actor`; decisions D1 to D8; AGENTS.md renamed "kernel" to `application.actor` and "fake hardware" to simulated device adapters. ArchUnit (test library, D5) is pending the teachers' approval.
- **Wrong, and how it was noticed:** an independent review (Claude Opus 5.5) against the assignment, the airlock SPEC.md and AGENTS.md raised findings that were applied and then refined in review; AGENTS.md first listed ArchUnit as allowed before it was approved, corrected to pending.
- **Skill used (if any):** none.

### 4. Test architecture (TEST.md 3.1)
- **Date / author:** 2026-11-15, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** fill TEST.md section 3.1: the kinds of tests, the coverage gate and the architecture tests.
- **Context given:** SPEC.md section 3.4 (pull request #3), TEST.md, AGENTS.md, tracecheck/README.md, the assignment PDF.
- **Prompt (summary):** a brainstorming session on the kinds of tests to support, JaCoCo coverage and ArchUnit dependency tests.
- **Accepted:** three kinds of tests (unit, system, architecture); system scenarios as Gherkin feature files for the inputs, with tracecheck checking the expected logs; ArchUnit rules from SPEC.md Table 5 and the Forbidden list; a JaCoCo gate; `mvn verify` as the one command. Cucumber (cucumber-java, cucumber-junit-platform-engine), ArchUnit and JaCoCo (build plugin) are pending the teachers' approval.
- **Wrong, and how it was noticed:** the agent proposed seven kinds of tests, including component tests of one active object; reduced to three by us. It recommended own scenario files over Cucumber; we chose Cucumber for the inputs, keeping tracecheck for the outputs. It proposed a coverage gate on `domain` only (100% branch); we set 90% line and branch over the whole project. An independent review (Claude Opus 5.5) found that AGENTS.md read as if the libraries were approved, that ArchUnit can check caught exceptions but not unbounded queues in general, and that "tests only through `launcher`" contradicted unit tests; corrected.
- **Skill used (if any):** superpowers:brainstorming, superpowers:writing-plans.

### 5. Static checks (TEST.md 3.1)
- **Date / author:** 2026-11-15, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** choose the formatter, linters and bug-pattern checker, and the guidelines for using them; closes the linter choice left open in entry 4.
- **Context given:** TEST.md and AGENTS.md as of pull request #4, SPEC.md section 3.4, the chosen tools (Spotless, PMD, Checkstyle, SpotBugs).
- **Prompt (summary):** how to adapt AGENTS.md, SPEC.md and TEST.md to Spotless for formatting, PMD and Checkstyle for linting and SpotBugs for bug patterns.
- **Accepted:** Spotless with google-java-format for formatting, Checkstyle and PMD for linting, SpotBugs for bug patterns; compiler warnings as errors, as in the airlock example; general guidelines only (a rule is turned off only where it contradicts the design, with its reason in the tool's configuration; overlap between tools is accepted; never weaken a check to pass); SPEC.md unchanged. The four plugins are pending the teachers' approval.
- **Wrong, and how it was noticed:** the agent first wrote tool-specific settings into TEST.md and AGENTS.md (rule names per Forbidden construct, SpotBugs effort and threshold, suppression syntax, minimum versions); we kept general guidelines only and left the settings to the tools' configuration in the scaffold PR.
- **Skill used (if any):** none.

### 6. Java scaffold
- **Date / author:** 2026-11-15, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** a Maven build for Java 21 that runs every check with one command, with a hello world that proves each library works.
- **Context given:** AGENTS.md, SPEC.md section 3.4 and TEST.md section 3.1 as of pull request #5.
- **Prompt (summary):** a Maven scaffold with a hello world proving each library (unit, system, architecture, logging, configuration).
- **Accepted:** Maven wrapper (Maven 3.9.9, generated from the official Apache tarball, since Homebrew could not install Maven on this machine) and `./mvnw verify` as the one command; the hello world in `launcher` only, writing `Out(Launcher, Hello)` to the log, other packages empty; unit tests, ArchUnit rules from SPEC.md Table 5 and the Forbidden list, and system scenario S0 through Cucumber and tracecheck; the JaCoCo gate (90% line and branch); Spotless, Checkstyle, PMD and SpotBugs with each rule turned off and its reason in `config/`; the `package-info` classes make every package non-empty for ArchUnit, so its rules stay strict (no empty results allowed). `S0_hello.expected.txt` is a draft for review. Pending the teachers' approval: Cucumber, ArchUnit, JaCoCo, Spotless, Checkstyle, PMD, SpotBugs.
- **Wrong, and how it was noticed:** the agent first proposed placeholder classes in every package; reduced by us to `launcher` only. It proposed a global `archRule.failOnEmptyShould=false`; replaced by `allowEmptyShould` on the rules for still-empty packages only. ArchUnit cannot check `catch (Throwable)`, because javac compiles try-with-resources to a synthetic catch of `Throwable`; that check moved to Checkstyle, ArchUnit keeps `catch (Exception)`. TEST.md 3.1 and the `mvn` commands in AGENTS.md and TEST.md updated to match. Task reviews (Claude Opus 5.5) found that the clock, sleep and executor rules missed `LocalDateTime.now()`, `TimeUnit.sleep`, executor subclasses and `Timer`, that JaCoCo appended stale coverage across builds, and that Checkstyle and ArchUnit both checked synchronized methods; all corrected. An independent review (Claude Opus 5.5) of the pull request found that the empty-result allowance was unneeded under Maven and that a commented empty catch passed Checkstyle; corrected, and SpotBugs now also checks the tests. The agent turned off about 30 PMD and SpotBugs rules so that no two tools reported the same defect, each handover resting on a few probes; in review (entry 9) we dropped them: a rule is turned off only where it contradicts the design, and overlap is accepted. Compiler warnings are errors, as in the airlock example.
- **Skill used (if any):** superpowers:brainstorming, superpowers:writing-plans, superpowers:subagent-driven-development.

### 7. Actor runtime design (SPEC.md 3.1.1, 3.2.1)
- **Date / author:** 2026-11-16, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** design the actor runtime in `application.actor`, a light framework for the tunnel's components, before implementing it.
- **Context given:** SPEC.md, TEST.md and AGENTS.md as of pull request #7, the airlock Java example.
- **Prompt (summary):** a brainstorming session on the actor model: base actor, message contracts, how it meets the ports.
- **Accepted:** a runtime generic over message types, on the JDK only, independent of `application.port` (D9); an open base class `Actor<T>` with `onMessage` as the one extension point (D10); one `spawn` per actor, with mailboxes created on first `ref` of a typed `ActorId` (D11); timer and messages ordered by arrival time (D12); `EventLog` as its own class; the inbox capacity, poll time and speed in an `ActorSystemConfig`, with defaults; one `ActorSystem` per run, owning its hidden `RunContext`; diagrams in 3.1.1 and 3.2.1.
- **Wrong, and how it was noticed:** the agent first had the runtime implement `application.port`; we separated them, since a port may be carried by another transport (MQTT, Kafka). It proposed a fixed decide/act loop; we chose an open base class. It proposed two-step wiring (addresses, then actors); we asked for one factory method. It followed the worked example in handling messages before an expired timer; comparing the options on tunnel cases (a busy road starving the maximum-green timeout, the last car leaving just before a clearing timeout) led to ordering by time. A section 3.5 for the runtime was moved to 3.1 and 3.2. It described the tunnel's decision function, ports and decide/act steps in the runtime's section and diagrams; we kept the runtime generic, leaving those to the tunnel's design. An independent review (Claude Opus 5.5) found that a full mailbox could freeze actors (a send to self, a cycle, a crashed actor), that the log was in test time while tracecheck expects real-system time, that `Out` and sends were not tied, that no one wrote the log file, and that one timer per actor was too few for simulated cars; corrected: `self()` removed, a bound on messages in a cycle, `Crash` logged and the run stopped, a speed factor (later moved to `ActorSystemConfig`), `out` before send, `launcher` writes the log in a `finally`, named timers. A proposed `DecidingActor` helper was declined to keep the runtime generic. A Mermaid label with `::` broke a diagram; diagrams now checked with Mermaid's parser.
- **Skill used (if any):** superpowers:brainstorming.

### 8. Actor runtime implementation
- **Date / author:** 2026-11-16, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** implement the actor runtime of SPEC.md 3.1.1 in `application.actor`, with its unit tests and the ArchUnit rules that keep it on the JDK only.
- **Context given:** SPEC.md, TEST.md and AGENTS.md as designed in entry 7; an implementation plan written from them (not kept).
- **Prompt (summary):** execute the plan task by task, test first.
- **Accepted:** `ActorSystemConfig`, `ActorId`, `ActorRef`, `Mailbox` (with `Envelope`), `Actor`, `Timers`, `RunContext`, `EventLog`, `ActorSystem`; 50 runtime tests on real threads, run five times in a row; `application.actor` and `application.port` limited to the JDK by ArchUnit.
- **Wrong, and how it was noticed:** PMD found field names matching methods, a literal in a condition, too many methods and tests with several assertions; fixed in the code (timers moved to `Timers`), no check weakened. A mailbox test was flaky, measuring scheduling delay instead of the stamp; rewritten to test the property. An independent review (Claude Opus 5.5) found that an actor spawned under a second id left that id's mailbox marked as spawned, and that an interrupt ended an actor with no `Crash` line; both fixed test first. Seven minor findings deferred (null messages, stamp bound, lines after stop, `stop()` from an actor's thread, crash visibility for the launcher, timers set from another thread, refusal messages untested).
- **Skill used (if any):** superpowers:writing-plans, superpowers:executing-plans, superpowers:test-driven-development.

### 9. Review of the stack (pull requests #2 to #8)
- **Date / author:** 2026-11-16, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-fable-5-2
- **Goal:** review the draft pull requests as one stack, for gaps, stale content and simplifications, and fix each finding in its pull request.
- **Context given:** the six pull requests; SPEC.md, TEST.md and AGENTS.md as they are after the last one.
- **Prompt (summary):** look for gaps and misconceptions, stale content, improvements and simplifications; keep the documents short.
- **Accepted:** timers divided by the speed in the runtime, with a test at speed 4 (D8: nothing divided them before); the clock multiplied before truncating to ms; a `Crash` line fails every scenario; a plain `boolean` for a mailbox's spawned flag, which the system's lock already guards; `mailboxCapacity`; `package-info` files reduced to one line pointing to Table 5; stale lines on `launcher` and the JaCoCo version corrected; the static-check guidelines changed from "no two tools check the same thing" to "a rule is turned off only where it contradicts the design", dropping about 30 exclusions, and compiler warnings made errors, as in the airlock example; the implementation plan removed.
- **Wrong, and how it was noticed:** the review replaced the runtime's `ConcurrentHashMap`s by `HashMap`s, as one lock or one thread already guards them; PMD (`UseConcurrentHashMap`) refused it, and they were kept rather than weaken the check. It also proposed logging S0 through the runtime's `EventLog`; not done, since the log's time would no longer be exactly 0 ms and wiring `launcher` to the runtime is the next iteration. Renumbering Figures 7 to 9 was left until sections 3.1 to 3.3 have their diagrams.
- **Skill used (if any):** none.

### 10. Actor runtime without a log (SPEC.md 3.1.1, D8, D13)
- **Date / author:** 2026-11-17, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** review pull request #8 so that the actor runtime holds only what a minimal actor model needs, with nothing of the problem.
- **Context given:** pull request #8; SPEC.md, TEST.md and AGENTS.md as of that pull request.
- **Prompt (summary):** can the log be handled outside the runtime, by the components that address the problem?
- **Accepted:** the runtime knows no log format: `EventLog`, `out`, `ActorSystem.log()` and the `In`, `Out` and `Crash` texts leave it; it reports every delivery (an expired timer's included, on the actor's thread, before `onMessage`) and every crash to one `ActorObserver` per system (D13), so D7's "every message" is still kept in the loop. The speed factor leaves the runtime too: `launcher` gives shortened times and the event log multiplies its times back (D8). The event log itself, its format, `Out` and the speed are left to the tunnel's implementation (SPEC.md 3.1, a TODO). Documents first, then the code, test first: `ActorObserver` (with `NONE`) added, `EventLog`, `out` and the speed removed, `RunContext` reduced to the stop flag and the observer; the runtime tests read a test `Recorder` instead of the log; new tests for each part of the observer's contract (on the actor's thread before `onMessage`, crash reported before the run stops and stopping even if the observer throws, an observer's exception is a crash); the speed-4 timer test removed with the speed, to come back with `launcher`. `./mvnw verify` passes; the runtime tests passed five runs in a row.
- **Wrong, and how it was noticed:** the runtime of entries 7 to 9 held the expected logs' line format, the `In`, `Out` and `Crash` texts and a clock multiplied by the speed only for the log, so it was tied to this project's tests; noticed by us reviewing the pull request. The agent first proposed a log package (`application.log`) in this pull request; we kept only the extension point, as the log belongs to the tunnel's implementation.
- **Skill used (if any):** none.

### 11. CI pipeline (GitHub Actions)
- **Date / author:** 2026-11-17, Bruno Alves
- **Tool and model:** Claude Code (desktop), claude-opus-5-5
- **Goal:** a CI pipeline on GitHub Actions on top of pull request #8.
- **Context given:** pull request #8; README, AGENTS.md and TEST.md as of that pull request.
- **Prompt (summary):** a declarative pipeline with fail-fast stages (compile and static checks; unit and architecture tests; system tests), run on ready pull requests and after merges to main, with a release on main, and a pull request mergeable only after all checks pass.
- **Accepted:** one job with three fail-fast stages; a run on ready pull requests into any branch, on `main` and by hand (a manual run never releases); a release per merge to `main`, with the jar and the coverage report; a ruleset on `main`, to be set by the repository owner; the workflow run locally with act before the pull request; a `skipUnitTests` property, used only by CI, so that no test runs twice. `-T1C` rejected (one module, no gain).
- **Wrong, and how it was noticed:** TODO (students).
- **Skill used (if any):** superpowers:brainstorming, superpowers:writing-plans, superpowers:subagent-driven-development.

### 12. Tunnel behavior specification
- **Date / author:** 2026-12-01, Nathália Couto
- **Tool and model:** Copilot SDK in VS Code (model not exposed to the session).
- **Goal:** complete the tunnel behavior contract in SPEC.md and TEST.md before controller implementation.
- **Context given:** SPEC.md, TEST.md, AGENTS.md, README.md, the assignment PDF, and the existing scenario/tracecheck conventions.
- **Prompt (summary):** after finding the tunnel behavior and scenarios were TODO, the user chose specification-first and deferred code until a test-first pull request; clarify traffic flow, hold and clearance timings.
- **Accepted:** red/green lights; a 30 s hold after an opposite-direction request; wait for the lane to empty and the old red to be acknowledged; a 5 s all-red clearance; 60 s batch-clear bound, 25 s signal-handoff bound and 120 s total green-response bound. Updated SPEC.md and TEST.md only; code and scenarios remain for the test-first implementation.
- **Wrong, and how it was noticed:** an initial draft allowed immediate direction switching and could alternate green without giving a waiting direction time to start; identified while tracing the state machine, then clarified with the user and added the hold and all-red interval. The shell initially selected Java 8, so Spotless could not load; rerunning with the installed JDK 21.0.12 passed `spotless:apply` and `verify`. No independent review was run.
- **Skill used (if any):** none.

### 13. First lane-coordinator transition
- **Date / author:** 2026-12-01, Nathália Couto
- **Tool and model:** Copilot SDK in VS Code (model not exposed to the session).
- **Goal:** begin the domain implementation with the first request transition.
- **Context given:** SPEC.md, TEST.md, AGENTS.md, and the existing JDK actor runtime.
- **Prompt (summary):** start implementing the tunnel controller incrementally, using test-driven development without writing the full test suite now.
- **Accepted:** added a focused T13 test first, then implemented the pure domain transition from an initial request to `Opening(direction)` plus `Green(direction)`. Both directions and the event-log message forms are checked. The coordinator actor and remaining transitions are not implemented yet.
- **Wrong, and how it was noticed:** the first full verification found PMD violations in the new test's assertion style; split the checks and added assertion messages without weakening rules. `./mvnw spotless:apply` and `./mvnw verify` then passed under JDK 21.0.12.
- **Skill used (if any):** java-lsp-tools.

### 14. Opening and green-acknowledgement transitions
- **Date / author:** 2026-12-01, Nathália Couto
- **Tool and model:** Copilot SDK in VS Code (model not exposed to the session).
- **Goal:** continue the coordinator's pure domain decisions through T16.
- **Context given:** SPEC.md 3.3 and TEST.md 3.1; the existing T13 implementation.
- **Prompt (summary):** continue implementation in small TDD increments, surface any uncertain decisions, and report completed and remaining work.
- **Accepted:** added focused failing tests, then implemented T14 request counting during `Opening`, one `StartHold(activeDirection)` action for the first opposite request only, and T15/T16 selection of `Active` or `Holding` when green is acknowledged. Updated T13's result to include immutable waiting counts and action lists; covered both directions and repeated requests. No actor, timers, ports, launcher wiring, or scenarios were added.
- **Wrong, and how it was noticed:** verification first flagged repeated `"direction"` literals under PMD; replaced them with one named constant. `./mvnw spotless:apply` and `./mvnw verify` passed under JDK 21.0.12, including architecture and coverage gates.
- **Skill used (if any):** none.

### 15. Coordinator completion and tunnel runtime
- **Date / author:** 2026-12-02, Nathália Couto
- **Tool and model:** Copilot SDK in VS Code (model not exposed to the session).
- **Goal:** implement coordinator transitions T17-T30 and wire the tunnel's actors, simulated devices, event log, and launcher.
- **Context given:** SPEC.md, TEST.md, AGENTS.md, and the existing coordinator and actor runtime.
- **Prompt (summary):** continue the system implementation in small increments, keep decisions documented, and report completed and missing work.
- **Accepted:** completed the remaining coordinator state and message handling, including queueing, entry/exit accounting, red confirmation, clearance, and next-direction selection. Added the end controller and coordinator actors, simulated devices, message/event ports, speed-scaled configuration, event-log adapter, `Launcher.startSystem`, and the driver-facing `TunnelRun`. Clarified the T16 fresh-hold rule and request selection during clearance in SPEC.md. Added focused transition, device, log, shutdown, and system handoff tests; `./mvnw verify` passes with the existing 90% line and branch gates.
- **Wrong, and how it was noticed:** the first handoff smoke test assumed A's asynchronous arrival would be processed first; the observed trace showed B could win the initial race. The test now accepts either first direction and checks the invariant that it turns red before the queued opposite turns green. PMD and JaCoCo also found issues during integration; fixed the implementation/tests without weakening checks or editing expected logs.
- **Skill used (if any):** java-lsp-tools.

### 16. Interactive command-line runner
- **Date / author:** 2026-12-02, Nathália Couto
- **Tool and model:** Copilot SDK in VS Code (model not exposed to the session).
- **Goal:** expose the simulated tunnel to a user through the command line.
- **Context given:** SPEC.md, TEST.md, and the launcher/runtime implementation.
- **Prompt (summary):** create an interactive command-line runner; the user chose line-based commands and the existing default configuration.
- **Accepted:** `Main` starts the actor system and accepts `arrive`, `enter`, `exit`, `help`, and `quit`; invalid input is reported and EOF shuts down cleanly. The default configuration writes `target/events.log`. Added focused scripted-input tests and documented the command grammar and shutdown behavior in SPEC.md, TEST.md, and README.md.
- **Wrong, and how it was noticed:** `Main` previously only wrote the hello log; the command-line entry point now starts `Launcher.startSystem` instead. Review also highlighted that actor messages may still be pending at stop, so shutdown behavior is documented and the full event log is only written when the run stops.
- **Skill used (if any):** none.

### 17. Build back to green: live event output (D18)
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** make `./mvnw verify` pass again on `main`, which failed in `MainTest.printsLiveSignalEventsBeforeStopping`.
- **Context given:** SPEC.md, TEST.md, AGENTS.md; the failing build output; `Launcher`, `Main`, `EventLog`.
- **Prompt (summary):** evaluate the state of `main`, plan what is missing, then implement it phase by phase.
- **Accepted:** the event log already accepted a live consumer, but `Launcher.startSystem` never passed one and `Main` never printed; added `Launcher.startSystem(Config, Consumer<String>)` and `Main` passes its output. `EventLog` and `MainTest` cited a D18 that SPEC.md did not have: added D18 (live output) to Table 6 and to the command-line runner section, spec first; `MainTest` now cites D17 and D18 instead of D16 (bounded response). README: JDK 21 required (on JDK 25 JaCoCo fails with "Unsupported class file major version 69"), Windows notes, and the console now shows events live.
- **Wrong, and how it was noticed:** the first evaluation blamed the failing test on the environment (JDK 25 breaking JaCoCo); rerunning with JDK 21 failed the same way, which showed the feature was simply not wired. The first plan also claimed transitions T2-T6, T8-T11, T20, T21, T25 and T29 had no test. Gustavo rejected that plan and asked for it to be redone. The second pass checked each claim and found these transitions cited through ranges (`Verifies: T17-T30`), though T1-T12 were checked only by a smoke test.
- **Skill used (if any):** none.

### 18. End controller as a state machine (T1-T6)
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** make the end controller's code conform to its state machine in SPEC.md 3.3.
- **Context given:** SPEC.md 3.3, the `LaneCoordinator` decision function as the model to follow, `EndController`, `EndControllerMessage`, `DeviceMessage`.
- **Prompt (summary):** the SPEC gives the controller four states (Red, TurningGreen, Green, TurningRed), but the code was a stateless relay; we chose to give the code its state rather than simplify the SPEC.
- **Accepted:** a pure decision function `domain.EndControllerDecision` (D4), test first: a table test of T1-T6 (forwarding checked in all four states) and of the 40 ignored (state, message) pairs; `EndController` now only runs it and sends what was decided. Behaviour changes: a light command that does not fit the state, a confirmation of no change under way and any message naming the other end are ignored, where the relay forwarded them or crashed. SPEC.md 3.3: T2 corrected from `Exited(d)` to `Exited(opposite(d))`, matching the device's T10 (an exit is reported at the destination end), and the ignored messages listed.
- **Wrong, and how it was noticed:** the SPEC's T2 (`Exited(d)`) contradicted T10 (`Exited(opposite(d))`); found while writing the table test from the diagram. Checked before ignoring out-of-state commands that the coordinator sends `Red` only after the green acknowledgement (`Holding` is reached only through T16), so the controller never drops a command the protocol relies on.
- **Skill used (if any):** none.

### 19. System-test infrastructure and scenario inputs (S1-S4)
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** run the scenarios of TEST.md against the real system; until now the only scenario, S0, started the hello-world launcher, so no system test touched the tunnel.
- **Context given:** SPEC.md, TEST.md 2 and 3, `ScenarioSteps`, `Launcher`, `TunnelRun`, tracecheck/README.md, the airlock skills.
- **Prompt (summary):** implement the missing parts of the plan, test first, phase by phase.
- **Accepted:** spec first: SPEC.md Table 4b (the event log's names and the two lines of every hop), TEST.md 3.3 (step vocabulary with named-time waits, `the light at A turns green`, `drivers A and B arrive together`, whole-log checks). Then `ScenarioSteps`/`ScenarioRun` start the system through `launcher`; `LogProperties` checks P1 and P2 over the whole log, from the devices' lines, with unit tests that break each part (`P1CheckTest`, `P2CheckTest`); `Tracecheck` runs on `python3`, `python` or `py`; each run keeps its own log and verdict. Feature files S1-S4 (inputs only). S0, `Launcher.start` and `Config(Path)` removed. Skills `derive-expected-log`, `add-scenario`, `review-state-machine` adapted from the airlock example into `.github/skills/`.
- **Wrong, and how it was noticed:** TEST.md's S2 waited `GREEN_RESPONSE_LIMIT + EVENT_SEPARATION`; tracing the coordinator's machine showed that, with no vehicle entering, both requests stay latched and the lights alternate every 35 s, so the log would hold four handoffs and the stop would fall near an event; S2 now stops after the second green. TEST.md's S1 placed the second exit exactly at `MAX_CROSSING_TIME` after the red command, the edge of its own assumption; moved one `EVENT_SEPARATION` earlier. My first version of the test code had 25 PMD findings (too many methods and asserts, complexity, `System.out`); fixed in the code, no rule weakened. All four scenarios passed at their first run: the behaviour already existed, so entry 21 checks that they can fail.
- **Skill used (if any):** none (the three skills were written in this task).

### 20. Expected logs S1-S4 by an independent oracle
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code subagent (general-purpose), claude-opus-5-5, in a fresh context
- **Goal:** expected logs that do not share the mistakes of the session that read the code.
- **Context given:** only SPEC.md, TEST.md, tracecheck/README.md, the skill and the four feature files; told not to open `src/`, `target/`, `config/`, actual logs, the agent log or the git history, and to run nothing. It confirmed it read only those files.
- **Prompt (summary):** follow `derive-expected-log`: every hop, transition ids in comments, the time bounds of TEST.md 3.3, `or`/`...` only where the specification leaves the order open; report every interpretation.
- **Accepted:** the four files, unchanged: S1 and S4 complete with no gaps; S3 two alternatives (one per run); S2 six alternatives (A or B first, times three orders of the second request against the first green), with `...` only in the race. All matched at the first run; the ten S2 runs matched alternatives 2, 3, 5 and 6, so the race really varies.
- **Wrong, and how it was noticed:** its report found that TEST.md's coverage column overstated S3 (T20, T22, T26 are only in unit tests; its first run empties the lane before the red command, not just before the acknowledgement) and understated S2 (it can take T18); TEST.md corrected. It also noted that tracecheck's README does not say whether a line may carry two `within` bounds, so the `MAX_HANDOFF_DELAY` bound sits on the acknowledgement line. **The students must still review these files** (assignment section 7).
- **Skill used (if any):** derive-expected-log.

### 21. Evidence that the system tests can fail
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** since every scenario passed at once, show that they detect real faults (airlock README, "prove early that your adapted setup really tests something").
- **Context given:** `LaneCoordinatorActor`, `CoordinatorHandoff`, the scenarios.
- **Prompt (summary):** put one bug at a time in the controller, run the system tests, revert.
- **Accepted:** bug 1, no all-red interval (the clearance timer set to 0 ms): P1 failed in S1, in all ten S2 runs and in S3; S4, with no change of direction, still passed. Bug 2, clearance started at the red acknowledgement whatever the vehicles inside: P1 failed in exactly S1 and S3's second run, the only runs with vehicles inside at that moment. Both reverted (`git checkout`); recorded in TEST.md 3.1.
- **Wrong, and how it was noticed:** nothing rejected.
- **Skill used (if any):** none.

### 22. Design-conformance review of the decision functions
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** TEST.md criterion 3: each decision function against its state machine, ignored messages included.
- **Context given:** SPEC.md 3.3; `EndControllerDecision`, `EndDevice.onMessage`, `LaneCoordinator`, `CoordinatorRequests`, `CoordinatorTraffic`, `CoordinatorHandoff`.
- **Prompt (summary):** review transition by transition; report, do not change.
- **Accepted:** the end controller conforms (entry 18, with a table test of every transition and ignored message); the device conforms (T7-T12, `EndDeviceTest`). The coordinator conforms to T13-T30, with three findings for the students to decide: (1) `startClearance` goes to `Idle` when no one waits, a branch not in the diagram but unreachable, since `Closing` is entered only from `Holding`, which needs an opposite request; (2) a `HoldExpired` that arrives while still `Opening` is ignored, and T16 does not restart a hold already started, so the coordinator would stay `Holding` for ever: this happens only outside SPEC.md 2.4's assumption (the green acknowledged before the hold expires), but a robust design would latch the expiry; (3) an entry right after a green cannot be lost in `Opening`, since the device sends `LightSet` before `Entered` and each FIFO chain (device, end, lane) keeps that order.
- **Wrong, and how it was noticed:** nothing changed; findings (1) and (2) left to the students.
- **Skill used (if any):** review-state-machine.

### 23. Coordinator review findings: dead branch removed, lost hold documented
- **Date / author:** 2026-12-02, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** act on findings (1) and (2) of entry 22.
- **Context given:** entry 22; SPEC.md 3.3; `CoordinatorHandoff`, `LaneCoordinatorHandoffEdgeCasesTest`.
- **Prompt (summary):** the agent proposed documenting (2) and removing or guarding (1); we chose to document (2) and remove the dead code of (1).
- **Accepted:** (1) the `Closing -> Idle` branch of `startClearance` (no direction waiting) removed, with its unit-test case; SPEC.md 3.3 now states the invariant that makes it unreachable (`Closing` is entered only from `Holding`, which needs an opposite request) and a comment in `nextDirection` cites it. (2) SPEC.md 3.3 documents the limitation of a `HoldExpired` that arrives before the green acknowledgement, and the SPEC.md 2.4 assumption that excludes it; TEST.md's limitations cite it. `./mvnw verify` passes: 195 unit tests, 14 scenario runs, static checks and coverage.
- **Wrong, and how it was noticed:** nothing rejected. We preferred removing the branch to an exception guarding the invariant, as the invariant follows from the machine itself and is now written in the SPEC.
- **Skill used (if any):** review-state-machine (entry 22).

### 24. Why E1 has no scenario (TEST.md 2)
- **Date / author:** 2026-12-06, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** answer, in the test plan, the gap found when evaluating the scenarios: the exception flow E1 (an actor crashes) has no scenario.
- **Context given:** SPEC.md (Table 2, 2.4, 3.1.1, D3, D9, D16), TEST.md 1 to 3, the actor runtime's crash tests.
- **Prompt (summary):** evaluate the scenarios; explain why E1 has no scenario; then write that explanation where a reviewer would look for it.
- **Accepted:** a note after the scenario table: E1 is a guarantee of the actor runtime, tested by its unit tests; no valid driver input crashes an actor, so a scenario would need a fault hook used only by the tests; the SPEC defines no controller reaction after a crash; every scenario still fails on a `Crash` line. The Limitations paragraph points to it. Written on the report's branch (pull request #10), after merging `main` into it.
- **Wrong, and how it was noticed:** the first draft said the system "must not have" a fault hook, citing TEST.md 3.1, which says only that system tests use the system through `launcher`; reworded to what 3.1 says. The comparison with the airlock (whose E1, a stuck door, has a controller reaction and so its own scenarios) was kept for the oral discussion, not the document.
- **Skill used (if any):** none.

### 25. Retrospective draft points (RETROSPECTIVE.md)
- **Date / author:** 2026-12-06, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** fill the sections the assignment asks of the retrospective (section 5) with points drawn from the agent log, for the students to rewrite.
- **Context given:** RETROSPECTIVE.md (the former REPORT.md), AGENT_LOG.md, the assignment PDF.
- **Prompt (summary):** propose what the retrospective is missing, then write those points into it.
- **Accepted:** REPORT.md renamed to RETROSPECTIVE.md, replacing the empty skeleton; sections added: what worked well, what did not work, what we would improve, collaboration between people and agents, agent mistakes (a table, each with its entry), and one heading per student for the personal reflections, left empty. Every point cites the entry it comes from; who did entries 12 to 16, how the roles rotated and each student's two rejected changes are left as TODOs.
- **Wrong, and how it was noticed:** the agent claimed that the assignment asks for no report, only a retrospective. It proposed moving REPORT.md's process content into RETROSPECTIVE.md, then shrinking or deleting the report. Gustavo corrected it: the report is the retrospective, so the file was renamed, not taken apart. The first proposal also placed the coordinator's immediate switching in entry 13; reading the log showed it is entry 12. The assignment asks for reports "written by you, short and personal": these points are a draft for the students to rewrite, and the personal reflections are theirs.
- **Skill used (if any):** none.

### 26. Retrospective completed for review; code review checklist
- **Date / author:** 2026-12-06, Gustavo Oliveira
- **Tool and model:** Claude Code (VS Code), claude-opus-5-5
- **Goal:** fill the retrospective's remaining sections, and add the code review checklist the assignment asks for (section 6), which the repository did not have.
- **Context given:** RETROSPECTIVE.md, AGENT_LOG.md, SPEC.md 2.2 and 3.3, AGENTS.md, the assignment PDF, the airlock example's checklist (`java/AGENT_LOG.md`), the git history.
- **Prompt (summary):** propose what else the retrospective could hold, then do all of it.
- **Accepted:** RETROSPECTIVE.md, which gets an introduction, a problem analysis (the two hazards, and the 120 s bound as the sum of the hold, the crossing, the all-red interval and the handoff), the problem domain, a conclusion and the airlock reference. New points: the specification as a living document; no review checklist until the end; libraries adopted before approval; Copilot and Claude Code; the division of roles without rotation, as the students decided. A code review checklist, adapted from the airlock example to the tunnel, added to this log, and AGENTS.md now requires it. Entries 12 to 16 had Copilot as their author; set to Nathália Couto, who committed them.
- **Wrong, and how it was noticed:** the first plan put the checklist in a new pull-request template; the airlock example keeps it in the agent log, and the assignment asks for the repository laid out as in the example, so it moved there. The first airlock reference had an invented title; replaced by the title of its README. The personal reflections, each student's two rejected changes, the review of the expected logs and the teachers' answer on the libraries are left to the students.
- **Skill used (if any):** none.
