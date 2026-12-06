# Retrospective

## Introduction

<!-- TODO -->

## Analysis

### Problem Analysis

<!-- TODO -->

### Design

The design chosen splits the implementation into two distinct spaces: **problem** and **solution**. Having this clear separation not only brings some important quality attributes to the architecture, like **extensibility** and **modifiability**, but also separates responsibilities, as it encapsulates under different abstractions the complexity of each space.

**Problem Scope**

For the problem scope it was decided to use a **Hexagonal Architecture (aka Ports & Adapters)** [1], so clear boundaries can be set around ports, adapters and domain modules. This seems to make particular sense for this problem, as it was proposed to simulate fake hardware. By choosing this approach, it allowed the ports to be designed by contract, and it brings some extensibility for the future with a set of adapters implementing those ports. For now this adapter is specifically designed to simulate fake hardware, as requested for this assignment.

**Solution Scope**

The main concern in the solution space is concurrency, so it was decided to decouple this complexity from the problem space and address it through a very simple actor model. This model is inspired by previously existing implementations like Akka [2] or Erlang [3], and it solves a specific problem through a generic solution.

## Implementation

**Problem Domain**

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

## Conclusion

<!-- TODO -->

## References

[1] A. Cockburn, "Hexagonal (Ports & Adapters) architecture," Alistair Cockburn, Sep. 4, 2005. [Online]. Available: https://alistair.cockburn.us/hexagonal-architecture. Accessed: Dec. 1, 2026.

[2] Lightbend, Inc., "Akka documentation," Akka. [Online]. Available: https://doc.akka.io/. Accessed: Dec. 1, 2026.

[3] J. Armstrong, "Making reliable distributed systems in the presence of software errors," Ph.D. dissertation, Dept. Microelectron. Inf. Technol., Royal Inst. Technol. (KTH), Stockholm, Sweden, Dec. 2003. [Online]. Available: https://erlang.org/download/armstrong_thesis_2003.pdf. Accessed: Dec. 1, 2026.

[4] B. Böckeler, "Harness engineering for coding agent users," martinfowler.com, Apr. 2, 2026. [Online]. Available: https://martinfowler.com/articles/harness-engineering.html. Accessed: Dec. 1, 2026.

[5] J. Vincent et al., "Superpowers: An agentic skills framework & software development methodology that works," GitHub. [Online]. Available: https://github.com/obra/superpowers. Accessed: Dec. 1, 2026.
