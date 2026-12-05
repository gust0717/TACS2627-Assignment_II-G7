---
name: derive-expected-log
description: Writes the expected log of a tunnel scenario from the specification alone (SPEC.md state machines, Table 4 and Table 4b; TEST.md rules), as an independent test oracle. Use it in a fresh session that has not seen the code. It never reads the code or the actual logs. Adapted from the airlock example.
---

# Derive an expected log from the specification

An expected log is a test oracle: it says what the specification requires,
so it must not be influenced by what the program does. Work as if the code
did not exist.

## Read only

- SPEC.md: the requirements (section 2), the messages (Table 4), the names and
  lines of the event log (Table 4b) and the state machines (section 3.3).
- TEST.md: the scenario's row in section 2, and the rules in sections 3.3
  and 3.4.
- The scenario's feature file, `scenarios/<name>.feature`.
- `tracecheck/README.md`, for the notation.

Do not open `src/`, `target/`, any `*.actual.txt`, or the git history. If you
cannot write a line without them, the specification is incomplete: stop, and
say what is missing.

## Rules

1. Follow the feature file in time: each input, and each wait, in order;
   times are real-system times (TEST.md 3.4), so a wait of
   `OPPOSITE_REQUEST_HOLD` is 30 000 ms in the log.
2. Every hop between two components is two lines (SPEC.md Table 4b): the
   sender's `Out(...)`, then the receiver's `In(...)`. A driver input starts
   with `Out(Driver, ...)`. A timer expiry is only an `In` of `Lane`.
3. Each message a component receives (`In`) is followed by the outputs of
   the transition it triggers in that component's state machine, in the
   order the machine lists them; write the transition's id in a comment
   (`# T19`). A message with no transition in that state is ignored: its
   `In` line, and nothing after it.
4. A device logs its light output (`Out(DeviceA, Green(A))`) before its
   `LightSet` acknowledgement.
5. Where a requirement sets a time, label the line it counts from (`tB:`)
   and bound the later line: `within <ms> of tB` for "at most", `after <ms>
   of tB` for "not before", with the property and the named time in a comment
   (`# P2: GREEN_RESPONSE_LIMIT`). The bounds of TEST.md 3.3 are required.
6. Where the order of lines is not fixed by the specification (components
   working at the same time, a race), write each valid order as an
   alternative separated by `or`, or use `...` for the part that may vary.
   Never pick the order you expect the program to produce.
7. End without `...` unless later lines do not matter: the end of the log is
   checked too.

## Output

`scenarios/<name>.expected.txt`, starting with a comment that gives the
scenario's id, the requirements it checks, and that it was derived from the
specification only. Then report, for the students to review: every
transition the log takes, every time bound and the property it checks, and
every place where you had to interpret the specification.
