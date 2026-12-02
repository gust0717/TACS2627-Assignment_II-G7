---
name: review-state-machine
description: Reviews a tunnel component's decision function against its state machine in SPEC.md 3.3, transition by transition, including the messages that must be ignored. Use it after changing a decision function, and for the design-conformance criterion of TEST.md. It reports; it does not change the code. Adapted from the airlock example.
---

# Review a decision function against its state machine

Each component decides in a function with no I/O, threads or clock (D4):
(state, message) to (new state, actions). This review checks that the
function is exactly its state machine in SPEC.md 3.3.

| Machine | Decision function |
|---|---|
| End controller (T1-T6) | `domain/EndControllerDecision.decide` |
| Simulated end device (T7-T12) | `adapters/EndDevice.onMessage` (an adapter: its decisions are inline) |
| Lane coordinator (T13-T30) | `domain/LaneCoordinator.decide` and `CoordinatorRequests`, `CoordinatorTraffic`, `CoordinatorHandoff` |

## Steps

1. Read the state machine, its notes and Table 4 in SPEC.md. List the
   transitions with their ids.
2. Read the decision function, and nothing else of the code.
3. For each transition, find the code that implements it, and check the
   source state, the message and guard, the outputs in order, and the next
   state.
4. Check the other direction: every branch of the code is a transition of
   the diagram, or a message deliberately ignored.
5. For each state, list the messages that can arrive in it with no
   transition (sneak paths), and check that the code ignores them: no output,
   no change of state. Note those that may arrive in normal operation.
6. Check that the function does no I/O, reads no clock, and touches no
   shared state.

## Output

A table with one row per transition: id; source state and message; outputs
and next state in the diagram; where in the code; OK or the difference. Then
the ignored messages per state, and every branch of the code that is not in
the diagram. End with a verdict: conforms, or the differences to fix, in the
code or in the diagram. Change neither: the students decide.
