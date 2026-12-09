# Retrospective

## Introduction

This is the retrospective of group 7 for Assignment II. Our controller is pool problem 7: a single-lane tunnel with a traffic light at each end, written in Java 21 and built on the teachers' airlock worked example [6]. The two ends share one resource, the lane. The controller must never let traffic in from both ends at once, and it must not keep a driver at a red light for ever. The requirements and the design are in [SPEC.md](SPEC.md), and the test plan is in [TEST.md](TEST.md). This document looks back on how we got there: the design in brief, the process, what worked and what did not, and what we learned working with agents.

## Analysis

### Problem Analysis

The problem has two hazards, and each one became a temporal property that can be checked on the event log ([SPEC.md 2.2](SPEC.md#22-non-functional-requirements-temporal-properties)):

- **P1 (safety).** A head-on collision in the lane. The two lights are never green together. Before the opposite end turns green, the lane must be empty, the old red acknowledged, and `ALL_RED_CLEARANCE = 5 s` must have passed.
- **P2 (bounded response).** A driver who waits for ever at a red light. A request made at red gets a green within `GREEN_RESPONSE_LIMIT = 120 s`.

The 120 s bound is not arbitrary. It is the sum of the steps of a change of direction: the current green is held for `OPPOSITE_REQUEST_HOLD = 30 s`, the lane clears within `MAX_CROSSING_TIME = 60 s`, the all-red interval lasts 5 s, and the new green is acknowledged within `MAX_HANDOFF_DELAY = 25 s`. Fairness comes from the hold. Once the opposite end asks, the current direction keeps green for only 30 s more, so a steady stream from one end cannot starve the other (flow A2). The lane is the shared resource, so one coordinator owns it. The end controllers only request it and report what their sensors see.

### Design

The design chosen splits the implementation into two distinct spaces: **problem** and **solution**. Having this clear separation not only brings some important quality attributes to the architecture, like **extensibility** and **modifiability**, but also separates responsibilities, as it encapsulates under different abstractions the complexity of each space.

**Problem Scope**

For the problem scope it was decided to use a **Hexagonal Architecture (aka Ports & Adapters)** [1], so clear boundaries can be set around ports, adapters and domain modules. This seems to make particular sense for this problem, as it was proposed to simulate fake hardware. By choosing this approach, it allowed the ports to be designed by contract, and it brings some extensibility for the future with a set of adapters implementing those ports. For now this adapter is specifically designed to simulate fake hardware, as requested for this assignment.

**Solution Scope**

The main concern in the solution space is concurrency, so it was decided to decouple this complexity from the problem space and address it through a very simple actor model. This model is inspired by previously existing implementations like Akka [2] or Erlang [3], and it solves a specific problem through a generic solution.

## Implementation

**Problem Domain**

The tunnel's decisions live in `domain` as pure decision functions (D4). They take a state and a message, and return the next state and the messages to send, with no threads, I/O or clock.
- `EndControllerDecision` decides for each end (T1-T6).
- `LaneCoordinator` decides for the lane, with `CoordinatorRequests`, `CoordinatorTraffic` and `CoordinatorHandoff` (T13-T30).

The actors in `application` only run these functions and send what was decided. The simulated end devices are adapters (T7-T12). `launcher` starts the system with its times and a speed factor for the tests. The state machines are in [SPEC.md 3.3](SPEC.md#33-state-machines), and the packages are in [SPEC.md 3.4](SPEC.md#34-implementation-modules-and-dependencies).

**Solution Domain**

The solution domain implements a small actor model in `application.actor` package with one platform thread and one bounded mailbox per actor. The implementation was approached in SPEC.md where the following architectural artifacts can be found:
- [Domain model](SPEC.md#311-actor-runtime)
- [Sequence diagram](SPEC.md#321-one-message-through-an-actor)

## Development Process

### Spec-Driven Development

As requested in the assignment, the implementation followed a Spec-Driven Development (SDD) approach based on two major artifacts acting as live specifications but with distinct purposes:
- `SPEC.md`: where functional and non-functional requirements live, and design is specified
- `TEST.md`: where testing architecture along with test scenarios is described

In addition, there is an `AGENTS.md` specifically designed to orchestrate the AI agents working on this repository with guidelines and guardrails.

However, it is important to mention that these artifacts were not created in a single-shot run, but instead evolved along the project development.

### Harness Engineering

Beyond the artifacts mentioned in the previous subsection, which are also part of the whole harness implemented in the project [4], we decided to develop a couple more guides and sensors [4]:

**Guides**

- Code conventions and static checks (e.g. programming language):
  - https://github.com/gust0717/TACS2627-Assignment_II-G7/pull/2
  - https://github.com/gust0717/TACS2627-Assignment_II-G7/pull/5
- Architecture specification (e.g. project scaffolding, package dependencies):
  - https://github.com/gust0717/TACS2627-Assignment_II-G7/pull/3
- Testing architecture (e.g. test suites supported):
  - https://github.com/gust0717/TACS2627-Assignment_II-G7/pull/4

**Sensors**

- Static analysis (e.g. mvn verify)
- Unit tests (JUnit)
- System tests (JUnit + Cucumber)
- Structural tests (ArchUnit)
- Code Coverage (JaCoCo)
- CI pipeline (GitHub Actions)

Only after implementing all of this harness around the project, the AI agents were asked to proceed with the implementation. It is important to mention that some AI skills were used during the assignment. As the development was planned to first create the foundations and only afterwards proceed with the implementation, for most of the iterations we decided to use Superpowers skills [5]. They were particularly useful, as first we triggered a discovery phase through the brainstorming skill, then planned the work for agents, and mostly implemented by using a sub-agent approach.

## Testing

The testing approach mostly followed Test-Driven Development (TDD), which means the tests were developed before any implementation. This is particularly useful when following an SDD approach. However, this approach is divided by the different levels of tests supported by this project:
- **Unit**: whitebox strategy testing the main modules (classes) of the project and ensuring that the quality gate (e.g. code coverage) defined for the project is achieved
- **System**: blackbox strategy testing a set of scenarios by providing an input and checking if the output matches what is expected
- **Structural**: whitebox strategy to ensure the dependencies previously specified are indeed being followed

All of these levels of testing not only ensure the correct behaviour and design of the project, but also force our agent to respect what was previously specified, working as sensors as previously mentioned.

## What worked well

- **The specification as a living document.** Verification kept sending us back to SPEC.md and TEST.md, and we changed the specification first and then the code. Examples:
  - the hold and the all-red interval, added when tracing the first coordinator (entry 12);
  - D18, cited by the code but missing from SPEC.md (entry 17);
  - the end controller's T2, which contradicted T10 (entry 18);
  - S1's and S2's waits, moved off the time bounds (entry 19);
  - the scenarios' coverage column (entry 20);
  - the lost-hold limitation and the invariant behind the removed branch (entry 23);
  - why E1 has no scenario (entry 24).

  Each change went in with its entry, so the documents still say what the code does.
- **Independent oracles.** The expected logs were derived by an agent session that never saw the code (AGENT_LOG.md entry 20). Its report found two errors in TEST.md's coverage column: S3 was overstated and S2 understated. The table test written from the end controller's diagram found that SPEC.md's T2 contradicted T10 (entry 18). Both were mistakes in the specification, caught because the tests did not come from the code.
- **Sensors that force fixes in the code.** The static checks refused shortcuts. PMD's findings were fixed in the code each time (entries 8, 13, 19). A flaky mailbox test was rewritten to test the property instead of the scheduler's delay (entry 8). When PMD rejected a review's change from `ConcurrentHashMap` to `HashMap`, we kept the check (entry 9).
- **Pure decision functions.** Keeping every decision out of the threads (D4) had three benefits. Each state machine became testable as a table. The 90% coverage gate was easy to keep. The design-conformance review could read each transition in turn (entry 22).
- **Proving that the system tests can fail.** All four scenarios passed at their first run, so we injected two faults (entry 21).
  - With no all-red interval, P1 failed in S1, in every S2 run and in S3.
  - With the clearance started while vehicles were still inside, P1 failed in exactly the two runs that had vehicles inside.
- **A generic actor runtime.** We moved the log format and the speed factor out of the runtime (entry 10). That left a small library that knows nothing of the tunnel and reports deliveries and crashes to an observer.

## What did not work

- **Test first only at unit level.** The decision functions were written test first, but the system scenarios ran against the tunnel only late (entry 19). Until then, the only scenario started a hello-world launcher. When the scenarios arrived, the behaviour already existed and they passed at once, so they confirmed the code instead of driving it. In the meantime, the live console output (D18) was left unwired and `main` had a failing build (entry 17).
- **Agents over-building.** Left alone, the agent proposed more than was needed:
  - seven kinds of tests, of which we kept three (entry 4);
  - tool settings written into TEST.md and AGENTS.md (entry 5);
  - placeholder classes in every package (entry 6);
  - about 30 static-check rules turned off so that the tools would not overlap, which the review dropped (entry 9);
  - a log package inside the actor runtime (entry 10).
- **Rework from early choices.**
  - The first runtime held the expected logs' format and the speed factor (entries 7 to 9); it was redone in entry 10.
  - The first draft of the coordinator switched direction immediately, with no hold and no all-red interval (entry 12).
- **Timing at the edge.** TEST.md first placed S1's second exit exactly at `MAX_CROSSING_TIME`. S2's wait spanned four handoffs, so the stop fell near an event (entry 19). Both were found by tracing the state machine, not by a failing test.
- **Environment.** We lost time on JDK versions: the shell selected Java 8 (entry 12), and JDK 25 breaks JaCoCo (entry 17). We also lost time on the Windows `python3` alias. The JDK 25 failure first led to a wrong diagnosis (entry 17).
- **No review checklist until the end.** The assignment asks for every agent change to be reviewed with a short checklist (section 6). We reviewed against AGENTS.md's rules and relied on the sensors, but we wrote no checklist. We noticed only while writing this retrospective. The checklist is now in AGENT_LOG.md, as in the airlock example, and AGENTS.md requires it.
- **Libraries ahead of approval.** ArchUnit, Cucumber, the JaCoCo plugin and the Spotless, Checkstyle, PMD and SpotBugs plugins were adopted while still pending the teachers' approval (AGENTS.md, Forbidden). The whole harness rests on them, so we should have asked earlier.
  <!-- TODO (students): update when the teachers answer. -->

## What we would improve

- Write the main scenario's expected log before the coordinator, so that the system tests drive the implementation instead of confirming it.
- Pin the JDK in the build instead of relying on a note in the README.
- Run each scenario many times to measure flakiness. Today, only the race in S2 runs ten times.
- Stress P2. The simulated devices acknowledge at once, so no scenario comes near `GREEN_RESPONSE_LIMIT` or exercises `MAX_HANDOFF_DELAY`. A device with an acknowledgement delay would.
- Add a scenario with several changes of direction. Today, alternative flow A2 is seen with one switch only.
- Latch a hold that expires before the green is acknowledged (the limitation in SPEC.md 3.3) instead of relying on the assumption.
- Keep the agent log uniform. Entries 12 to 16 first named Copilot as the author, and they record no model, since the Copilot session did not expose it. The authors are now corrected; the models cannot be recovered.

## Collaboration between people and agents

- **A clear division of responsibilities.** The team split the work well. Once we had agreed on the solution together, each member took one area: one was responsible for the design and the specification, one for the tests, and one for the development.
- **No rotation of roles.** We did not rotate the roles. With the solution agreed and the division of work we adopted, each member could do everything their role required, so a rotation was not needed.
- **Work split, from the agent log:**
  - foundations (AGENTS.md, architecture, test architecture, static checks, scaffold, actor runtime, CI): entries 2 to 11, Bruno Alves;
  - tunnel specification, coordinator and command-line runner, with Copilot: entries 12 to 16, Nathália Couto;
  - end controller, system tests, oracles, fault injection and conformance review: entries 17 to 24, Gustavo Oliveira.
- **Tools.**
  - Claude Code (Opus 5.5, and Fable 5.2 for one review) and GitHub Copilot in VS Code.
  - The Superpowers skills (brainstorming, writing plans, subagent-driven development, test-driven development), for the foundations.
  - Three project skills adapted from the airlock example (`derive-expected-log`, `add-scenario`, `review-state-machine`), for the scenarios and the reviews.
- **Copilot and Claude Code.** Both followed AGENTS.md and passed the same sensors, but they left different trails.
  - The Copilot sessions did not expose their model, and no independent review was run on them (entry 12).
  - With Claude Code, the model is recorded and reviews ran in fresh sessions or isolated subagents (entries 2 to 4, 20). That is what let the oracle stay independent of the code.
  <!-- TODO (students): your own impression of the two tools. -->
  - Nathália (own impression): I prefer working with Claude, but I did not have Claude Pro at the time, and I have Copilot Pro through my U.Porto account, so I used Copilot. In other projects where I used Claude, I felt it wrote more structured, easier-to-read code than Copilot and made fewer mistakes. Still, I did not have many problems with Copilot in this project, so it is just a personal preference.
- **The agent proposed, we decided.** Examples:
  - Cucumber for the inputs, with tracecheck for the outputs (entry 4);
  - a stateful end controller instead of a relay (entry 18);
  - an isolated subagent as the oracle (entry 20);
  - documenting the lost hold and removing dead code, instead of adding an exception guard (entry 23).
- **Independent reviews.** A fresh agent session reviewing a pull request found what the session that wrote it had missed (entries 2 to 4, 8).
- **Pull requests and CI.** Changes went through pull requests reviewed by another member, with `./mvnw verify` in CI.

## Agent mistakes and how they were caught

| Mistake | How it was caught | Entry |
|---|---|---|
| Fake hardware placed outside the system | Independent review | 2 |
| AGENTS.md read as if the libraries were approved | Independent review | 3, 4 |
| Seven kinds of tests proposed | Our review | 4 |
| About 30 static-check rules turned off | Review of the stack | 9 |
| Actor runtime tied to the project's log format | Our review of the pull request | 10 |
| Coordinator switched direction with no hold or all-red interval | Tracing the state machine | 12 |
| Failing build blamed on JDK 25 | The same failure on JDK 21 | 17 |
| Plan claimed transitions had no test | Plan rejected and redone; the range citations (`Verifies: T17-T30`) | 17 |
| SPEC.md's T2 contradicted T10 | Table test written from the diagram | 18 |
| 25 PMD findings in the new test code | PMD, fixed in the code | 19 |
| TEST.md's coverage column wrong for S2 and S3 | The independent oracle's report | 20 |
| E1 note misquoted TEST.md 3.1 | Review of the draft | 24 |
| Report taken for a document the assignment does not ask for | Corrected by us: the report is the retrospective | 25 |

<!-- TODO (students): each student records at least two agent changes they rejected or corrected (assignment section 7); entry 11 still has a TODO. Record the students' review of the expected logs S1-S4 (entry 20) once done. -->

## Personal reflections

<!-- Each student writes their own: what they did, what they learned, and what working with agents cost and saved them (time reviewing what the agent wrote against the time it saved). -->

### Bruno Alves

I believe this project was a great opportunity to learn how to build software based on a SDD approach assisted by an AI agent. More than solving a specific problem it was a great opportunity to understand how the foundations (e.g. harness) of an AI project are important to leverage the implementation through different AI agents. 

From a personal perspective, I believe all the software industry is taking the first steps in this greenfield area, and in that sense having an approach where architecture arises and is specified upfront it is something that I like because allow us to be more focused on software architecture instead of implementation details (e.g. frameworks).

### Gustavo Oliveira

I greatly enjoyed the experience of developing this project with the configuration and use of agents. I'm no stranger to this approach since I use it at work, but the development of this project was also educational since I had the opportunity to exercise how to better configure the specs, tests, agents and logs, things which I often don't have time at work.

I participated mostly in the discussion of the problem and design of the solution, in the review of the colleagues' work and in the development of test scenarios and the code that implement them. In this context, the use of agents was very beneficial. They facilitated and accelerated the development of code, which allowed the team to spend more time and effort in the discussion, design and review of the solution.

### Nathália Couto

This project was a new experience for me. I had used AI in development before, but in an assisted way, writing the code together with it. Here the agent wrote almost all of the code, and I learned to guide it: specify first, ask for small test-first steps, and ask it to point out the decisions it was unsure of instead of making them alone. I think this will also make me better at AI-assisted development.

Building on Bruno's foundations, I used Copilot to complete the tunnel's specification in SPEC.md and TEST.md, and then to implement the lane coordinator (T13 to T30), the actors and simulated devices, the event log and the command-line runner. I asked it to work test first, but not to write the whole test suite, since the group had agreed that the full tests would be a separate task.

The agent's first draft of the coordinator switched direction immediately, with no hold and no all-red interval. I caught it while tracing the state machine, and we added both to the specification before the code. Later, a test assumed that end A always arrived first, but the trace showed that B could win the race, so the test now checks the invariant instead. PMD and JaCoCo also forced fixes in the code rather than in the rules. Looking back, I should have recorded the model and asked for an independent review of my sessions, as the rest of the group did with Claude Code.

## Conclusion

The controller meets its two properties on every scenario we run, and we have evidence that the tests would notice if it did not. Most of that confidence comes from the process rather than the code. The specification was written first and corrected whenever verification disagreed with it. The expected logs came from a session that never saw the code. The sensors refused shortcuts, for the agents and for us alike.

The agents wrote most of the code. Our work was deciding, reviewing and saying no: to the extra kinds of tests, to the rules turned off, to the runtime tied to our log format.

The main lesson is about timing. The system tests arrived late, so they confirmed the behaviour instead of driving it. Next time, the main scenario's expected log comes first, together with a review checklist from the first pull request.

## References

[1] A. Cockburn, "Hexagonal (Ports & Adapters) architecture," Alistair Cockburn, Sep. 4, 2005. [Online]. Available: https://alistair.cockburn.us/hexagonal-architecture. Accessed: Dec. 1, 2026.

[2] Lightbend, Inc., "Akka documentation," Akka. [Online]. Available: https://doc.akka.io/. Accessed: Dec. 1, 2026.

[3] J. Armstrong, "Making reliable distributed systems in the presence of software errors," Ph.D. dissertation, Dept. Microelectron. Inf. Technol., Royal Inst. Technol. (KTH), Stockholm, Sweden, Dec. 2003. [Online]. Available: https://erlang.org/download/armstrong_thesis_2003.pdf. Accessed: Dec. 1, 2026.

[4] B. Böckeler, "Harness engineering for coding agent users," martinfowler.com, Apr. 2, 2026. [Online]. Available: https://martinfowler.com/articles/harness-engineering.html. Accessed: Dec. 1, 2026.

[5] J. Vincent et al., "Superpowers: An agentic skills framework & software development methodology that works," GitHub. [Online]. Available: https://github.com/obra/superpowers. Accessed: Dec. 1, 2026.

[6] J. P. Faria, "Two-door airlock: a worked example," TACS, FEUP, 2026/27, GitHub. [Online]. Available: https://github.com/joaopascoalfariafeup/airlock. Accessed: Dec. 6, 2026.
