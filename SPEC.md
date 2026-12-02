# Single-lane tunnel: specification

> Follows the airlock worked example. Every item has an id (J, A, E, P, T, D, S) cited in the docs, the code (`// Implements: P1`) and the tests (`// Verifies: P1`).

## 1. Context

The controller manages a single-lane tunnel with one traffic light at each end,
A and B. Drivers approach either end; simulated detectors report waiting,
entry and exit events. The controller admits traffic in one direction at a
time and drives each light red or green. The test driver plays the drivers and
the simulated devices stand in for the detectors and lights.

## 2. Requirements

### 2.1 Functional requirements

#### Table 1. Users' journeys
| # | Journey |
|---|---|
| J1 | A driver approaches an end, waits for green, enters the tunnel, and exits at the other end. |
| J2 | Drivers approach both ends; the controller clears the current direction before admitting the waiting opposite direction. |

#### Table 2. Alternative and exception flows
| # | Flow | What the controller does |
|---|---|---|
| A1 | More than one driver waits in the current direction | Admit same-direction traffic while that end is green, unless the other end is waiting; hold green for `OPPOSITE_REQUEST_HOLD`, then command red and count entries already ordered before the red acknowledgement. |
| A2 | Both ends have waiting drivers | Serve the first request, then alternate direction batches while both ends remain queued. |
| E1 | An actor crashes | The run stops and the event log retains a `Crash` line; the controller does not recover or promise bounded response. |

### 2.2 Non-functional requirements: temporal properties

#### Table 3. Temporal properties
| # | Kind | Property | Hazard if violated |
|---|---|---|---|
| P1 | safety | The lights are never green together. The opposite end is not turned green until the current direction's last car has exited, its red-light change has been confirmed, and `ALL_RED_CLEARANCE = 5 s` has elapsed. The device's `Out(DeviceX, Green(X))` lines represent actual light changes. | A head-on collision in the single-lane tunnel. |
| P2 | bounded response | An end queued while its light is red gets an actual green output within `GREEN_RESPONSE_LIMIT = 120 s` of the coordinator receiving its `Request`: the current green is held for `OPPOSITE_REQUEST_HOLD = 30 s`; the lane then clears and the red acknowledgement arrives within `MAX_CROSSING_TIME = 60 s` after the red command; after `ALL_RED_CLEARANCE = 5 s`, the new green is acknowledged within `MAX_HANDOFF_DELAY = 25 s`. Actors, devices and the control path must remain responsive. | A driver waits indefinitely at a red light. |

### 2.3 Main journey, as the user sees it

```mermaid
sequenceDiagram
    actor DriverA
    participant DeviceA
    participant ControllerA
    participant Lane
    participant ControllerB
    participant DeviceB
    actor DriverB
    actor DriverA2
    DriverA->>DeviceA: Arrive(A)
    DeviceA->>ControllerA: Waiting(A)
    ControllerA->>Lane: Request(A)
    Lane->>ControllerA: Green(A)
    ControllerA->>DeviceA: Green(A)
    DeviceA->>ControllerA: LightSet(A, Green)
    ControllerA->>Lane: LightSet(A, Green)
    DriverA2->>DeviceA: Arrive(A)
    DeviceA->>ControllerA: Waiting(A)
    ControllerA->>Lane: Request(A)
    DriverA->>DeviceA: Enter(A)
    DeviceA->>ControllerA: Entered(A)
    ControllerA->>Lane: Entered(A)
    DriverA2->>DeviceA: Enter(A)
    DeviceA->>ControllerA: Entered(A)
    ControllerA->>Lane: Entered(A)
    DriverB->>DeviceB: Arrive(B)
    DeviceB->>ControllerB: Waiting(B)
    ControllerB->>Lane: Request(B)
    Note over Lane: Hold green for OPPOSITE_REQUEST_HOLD
    Lane->>Lane: HoldExpired(A)
    Lane->>ControllerA: Red(A)
    ControllerA->>DeviceA: Red(A)
    DeviceA->>ControllerA: LightSet(A, Red)
    ControllerA->>Lane: LightSet(A, Red)
    DriverA->>DeviceB: Exit(A)
    DeviceB->>ControllerB: Exited(A)
    ControllerB->>Lane: Exited(A)
    Note over Lane: Wait for an empty lane and confirmed red,<br/>then ALL_RED_CLEARANCE
    Lane->>Lane: ClearanceExpired(B)
    Lane->>ControllerB: Green(B)
    ControllerB->>DeviceB: Green(B)
    DeviceB->>ControllerB: LightSet(B, Green)
    ControllerB->>Lane: LightSet(B, Green)
    DriverB->>DeviceB: Enter(B)
    DeviceB->>ControllerB: Entered(B)
    ControllerB->>Lane: Entered(B)
    DriverB->>DeviceA: Exit(B)
    DeviceA->>ControllerA: Exited(B)
    ControllerA->>Lane: Exited(B)
```

### 2.4 Constraints, assumptions and exclusions

Constraints: Java 21; one platform thread and one bounded inbox per active
object; a single coordinator owns lane occupancy and direction allocation;
components communicate only through one-way message ports.

Assumptions: drivers obey red lights; a `Waiting` event precedes the
corresponding `Entered` event; all cars admitted before the red output exit,
and the old red acknowledgement arrives, within `MAX_CROSSING_TIME` of the
red command; every signal command is acknowledged within `MAX_HANDOFF_DELAY`;
the new green is acknowledged within `MAX_HANDOFF_DELAY` after the all-red
clearance interval; actors, devices and the control path continue to make
progress. In particular, a green command already in flight is acknowledged
before `OPPOSITE_REQUEST_HOLD` expires. The response budget is
`OPPOSITE_REQUEST_HOLD + MAX_CROSSING_TIME + ALL_RED_CLEARANCE +
MAX_HANDOFF_DELAY = GREEN_RESPONSE_LIMIT`.

Exclusions: amber lights, pedestrians, emergency vehicles, sensor or actuator
failures, recovery after an actor crash, a minimum green dwell measured from
the green output itself, user reaction time, and vehicle behavior that
violates a red signal. The 30 s hold starts when the coordinator receives an
opposite-direction request. A bounded response means the light's actual green
output, not that a driver enters.

## 3. Design

### 3.1 Structure

```mermaid
classDiagram
    direction LR
    class Driver
    class EndDeviceA
    class EndDeviceB
    class EndControllerA
    class EndControllerB
    class LaneCoordinator
    Driver ..> EndDeviceA : bounded input port
    Driver ..> EndDeviceB : bounded input port
    EndDeviceA ..> EndControllerA : sensor events
    EndDeviceB ..> EndControllerB : sensor events
    EndControllerA ..> LaneCoordinator : requests, occupancy, acknowledgements
    EndControllerB ..> LaneCoordinator : requests, occupancy, acknowledgements
    LaneCoordinator ..> EndControllerA : light commands
    LaneCoordinator ..> EndControllerB : light commands
    EndControllerA ..> EndDeviceA : light output
    EndControllerB ..> EndDeviceB : light output
```
**Figure 7.** *UML communication diagram of the tunnel components.*

Each active object has one bounded inbox. `EndDeviceA` and `EndDeviceB`
simulate the sensors and lights. Each end controller serializes that end's
sensor and light events, forwards sensor events to the lane coordinator and
acknowledges a light change only after the simulated light has changed.

#### Table 4. Messages
| Message | From → to | Meaning |
|---|---|---|
| `Arrive(A/B)` | Driver → EndDevice | A vehicle is waiting at that end. |
| `Enter(A/B)` | Driver → EndDevice | A vehicle enters from that end, after green. |
| `Exit(A/B)` | Driver → EndDevice | A vehicle from that direction has fully left the tunnel. |
| `Waiting(A/B)` | EndDevice → EndController | Detector reports a waiting vehicle. |
| `Entered(A/B)` | EndDevice → EndController → LaneCoordinator | A vehicle has entered from that direction. |
| `Exited(A/B)` | EndDevice → EndController → LaneCoordinator | A vehicle from that direction has left the tunnel. |
| `Request(A/B)` | EndController → LaneCoordinator | Request permission for the waiting direction. |
| `Green(A/B)` / `Red(A/B)` | LaneCoordinator → EndController → EndDevice | Change the named end's light. |
| `LightSet(A/B, Red/Green)` | EndDevice → EndController → LaneCoordinator | A light change has taken effect; this is the handoff acknowledgement. |
| `HoldExpired(A/B)` | Actor timer → LaneCoordinator | The `OPPOSITE_REQUEST_HOLD` for the current direction has elapsed. |
| `ClearanceExpired(A/B)` | Actor timer → LaneCoordinator | The `ALL_RED_CLEARANCE` interval before the named next direction has elapsed. |

Messages' `toString()` prints these forms, not record-generated forms. Every
message delivery and every actor send is logged, including sensor, light and
internal coordinator messages. Immediately before changing a simulated light,
the device logs the corresponding output, such as
`Out(DeviceA, Green(A))`; these output lines establish when a light actually
changes and are used to verify P1 and P2.

The coordinator counts waiting and in-tunnel vehicles by direction. The first
request at an idle lane starts a green-light handoff. While one direction is
green, same-direction vehicles may enter. The first request from the other
direction starts `OPPOSITE_REQUEST_HOLD`; the current light stays green during
that interval. When the timer expires, the coordinator commands red, then
waits for both the red acknowledgement and an empty lane. It holds both lights
red for `ALL_RED_CLEARANCE` before commanding green at the waiting end. If
both directions wait, the direction opposite the completed batch is served
next. If only one direction waits, it remains selected. Requests that have
not entered remain queued for their next turn. All timer deliveries are
messages and are logged like other deliveries.

The event log is an adapter built on `ActorObserver`: it records `In` before
each actor handles a message and `Crash` before the run stops. Actors record
`Out` before sending, and the test driver records its `Out` before an input is
sent through a launcher port. Times are monotonic elapsed milliseconds in
real-system time; `launcher` divides configured delays by `SPEED_FACTOR` and
the log scales elapsed time back. `launcher` writes the complete log after
`stop()` in a `finally` block, including on a failed run. Each line has the
tracecheck form `In(actor, message)  # N ms`, `Out(actor, message)  # N ms`,
or `Crash(actor, problem)  # N ms`.

#### Table 4b. Event-log names and lines

| Name in the log | Component | Logs |
|---|---|---|
| `Driver` | the test driver, or the command-line user, through `launcher`'s ports | `Out` of each input: `Arrive(d)` and `Enter(d)` to device `d`; `Exit(d)` to the device at the destination end, `opposite(d)` |
| `DeviceA`, `DeviceB` | the simulated end devices | `In` of each input and light command; `Out` of each sensor event and acknowledgement it sends; `Out(DeviceX, Green(X))` or `Out(DeviceX, Red(X))` immediately before its light changes, then `Out(DeviceX, LightSet(X, Green))` or `LightSet(X, Red)` |
| `EndA`, `EndB` | the end controllers | `In` of each message; `Out` of each message it sends, a light command to the device printed `Green(X)` or `Red(X)` |
| `Lane` | the lane coordinator | `In` of each message, timer expiries included (`HoldExpired(X)`, `ClearanceExpired(X)`); `Out` of each light command it sends |

Every hop between two components is therefore two lines, the sender's `Out`
then, later, the receiver's `In`. Starting a timer is not a message and is not
logged; an ignored message has its `In` line and nothing after it. For
example, a driver arriving at end A, at an idle tunnel, gives:

```text
Out(Driver, Arrive(A))
In(DeviceA, Arrive(A))
Out(DeviceA, Waiting(A))
In(EndA, Waiting(A))
Out(EndA, Request(A))
In(Lane, Request(A))
Out(Lane, Green(A))
```

Lines of components that run at the same time may interleave in any order; a
chain of hops caused by one input is in causal order.

#### 3.1.1 Actor runtime

Every active object is built on the actor runtime in `application.actor` (D3):
a library on the JDK only that knows nothing of the project, so it can become
a module of its own (D9). It writes no log: it reports what happens to an
observer, and the project decides what to make of it (D13).

```mermaid
classDiagram
    direction LR
    class ActorSystemConfig {
        <<record>>
        +DEFAULT$ ActorSystemConfig
        +mailboxCapacity: int
        +poll: Duration
    }
    class ActorSystem {
        +ActorSystem(ActorSystemConfig config)
        +ActorSystem(ActorSystemConfig config, ActorObserver observer)
        +ref(ActorId~T~ id) ActorRef~T~
        +spawn(ActorId~T~ id, Actor~T~ actor) ActorRef~T~
        +stop()
    }
    class ActorObserver {
        <<interface>>
        +NONE$ ActorObserver
        +received(String actor, Object message)
        +crashed(String actor, Throwable problem)
    }
    class ActorId~T~ {
        +name() String
    }
    class ActorRef~T~ {
        <<interface>>
        +name() String
        +tell(T message)
    }
    class Mailbox~T~ {
        -queue: ArrayBlockingQueue~Envelope~
    }
    class Envelope~T~ {
        <<record>>
        +message: T
        +arrivalNanos: long
    }
    class Actor~T~ {
        <<abstract>>
        #onMessage(T message)*
        #startTimer(String key, Duration after, T message)
        #stopTimer(String key)
    }
    class RunContext {
        ~received(String actor, Object message)
        ~crash(String actor, Throwable problem)
        ~stop()
        ~stopped() boolean
    }
    ActorSystem --> ActorSystemConfig : configured by
    ActorSystem *-- RunContext : creates one per run
    RunContext --> ActorObserver : reports to
    ActorSystem *-- "*" Mailbox~T~ : creates one per ActorId
    ActorSystem ..> ActorId~T~ : finds mailboxes by
    ActorRef~T~ <|.. Mailbox~T~ : implements
    Mailbox~T~ --> ActorId~T~ : named by
    Mailbox~T~ *-- "0..mailboxCapacity" Envelope~T~ : queues
    Mailbox~T~ --> "0..1" Actor~T~ : read by the thread of
    Mailbox~T~ ..> RunContext : checks stop flag while full
    Actor~T~ ..> RunContext : reports to, checks stop flag
```
**Figure 9.** *UML class diagram of the actor runtime.*

- **`ActorSystem`**: `ref(id)` returns an actor's address, creating its
  mailbox if needed; `spawn(id, actor)` attaches the actor and starts its
  thread, once per id. A message sent before its actor is spawned waits, so
  actors are wired in any order (D11). `stop()` stops and joins every actor,
  and fails if a mailbox was never spawned; `ref` and `spawn` after it are
  refused. One system is one run: it creates the run's `RunContext`, with the
  observer it is given (`ActorObserver.NONE` when none is).
- **`ActorSystemConfig`**: the mailbox capacity and the poll time; `DEFAULT`
  is 16 messages and 2 ms.
- **`ActorObserver`**: what the runtime reports, and the project's one way to
  see inside a run (D13). `received(actor, message)` is called for every
  delivery, an expired timer's included, on the actor's own thread, before
  `onMessage`, in the order the actor handles them. `crashed(actor, problem)`
  is called before the run stops. It is called from every actor's thread, so it
  must be safe to call from several threads at once; an exception it throws is
  a crash of the actor that called it. `NONE` does nothing.
- **`ActorId<T>`**: an actor's typed name, a constant compared by identity
  (a second id with the same name is refused); its name is the one reported.
- **`ActorRef<T>`**: `tell` puts a message in the mailbox, waiting while it is
  full until there is room or the run stops (D11).
- **`Mailbox<T>`**: hidden; the actor's inbox, a `java.util.concurrent.ArrayBlockingQueue` of
  `Envelope`s (message and arrival time), with the configured capacity; each
  message is stamped when it enters.
- **`Actor<T>`**: the base class. Its loop reports each message to the
  observer and calls `onMessage`, one message at a time, until the run stops
  (D10). Named timers: `startTimer(key, ...)` replaces the timer with that key,
  `stopTimer(key)` cancels it; the run waits the delay it is given, which
  `launcher` has already shortened for a faster run (D8); an expired timer's
  message is delivered before the messages that arrived after its deadline
  (D12).
- **`RunContext`**: hidden; what one run's threads share: the stop flag and the
  observer.

Rules for actors and their users:

- Mailboxes are bounded, so no cycle of actors may hold more messages in
  flight than its mailboxes' capacity, and no more than the capacity may be
  sent to an actor before it is spawned; the actors' design argues it (D11).
- An exception from `onMessage` is reported as a crash and stops the run.
- At stop, messages still waiting or in a mailbox are dropped and not
  reported.
- Threads stop by the flag, never by interrupt: an `InterruptedException` only
  ends a wait, restoring the flag.

**Extending it.** An actor extends `Actor<T>` and implements `onMessage`; the
project sees a run through its observer:

```java
static final ActorId<String> ECHO = new ActorId<>("Echo");
static final ActorId<String> SINK = new ActorId<>("Sink");

ActorSystem system = new ActorSystem(ActorSystemConfig.DEFAULT,
    new ActorObserver() {
      @Override public void received(String actor, Object message) {
        System.out.println(actor + " <- " + message);
      }
    });
system.spawn(SINK, new Actor<>() {
  @Override protected void onMessage(String m) {}
});
system.spawn(ECHO, new Actor<>() {
  @Override protected void onMessage(String m) { system.ref(SINK).tell(m); }
});
system.ref(ECHO).tell("hi"); // reports Echo <- hi, then Sink <- hi
```

### 3.2 Main scenario with internal interactions (S1)

```mermaid
sequenceDiagram
    participant Driver
    participant DeviceA
    participant EndA
    participant Lane
    participant EndB
    participant DeviceB
    actor DriverA2
    Driver->>DeviceA: Arrive(A)
    DeviceA->>EndA: Waiting(A)
    EndA->>Lane: Request(A)
    Lane->>EndA: Green(A)
    EndA->>DeviceA: Green(A)
    DeviceA->>EndA: LightSet(A, Green)
    EndA->>Lane: LightSet(A, Green)
    DriverA2->>DeviceA: Arrive(A)
    DeviceA->>EndA: Waiting(A)
    EndA->>Lane: Request(A)
    Driver->>DeviceA: Enter(A)
    DeviceA->>EndA: Entered(A)
    EndA->>Lane: Entered(A)
    DriverA2->>DeviceA: Enter(A)
    DeviceA->>EndA: Entered(A)
    EndA->>Lane: Entered(A)
    Driver->>DeviceB: Arrive(B)
    DeviceB->>EndB: Waiting(B)
    EndB->>Lane: Request(B)
    Note over Lane: Hold green for OPPOSITE_REQUEST_HOLD
    Lane->>Lane: HoldExpired(A)
    Lane->>EndA: Red(A)
    EndA->>DeviceA: Red(A)
    DeviceA->>EndA: LightSet(A, Red)
    EndA->>Lane: LightSet(A, Red)
    Driver->>DeviceB: Exit(A)
    DeviceB->>EndB: Exited(A)
    EndB->>Lane: Exited(A)
    Note over Lane: Wait for an empty lane and confirmed red,<br/>then ALL_RED_CLEARANCE
    Lane->>Lane: ClearanceExpired(B)
    Lane->>EndB: Green(B)
    EndB->>DeviceB: Green(B)
    DeviceB->>EndB: LightSet(B, Green)
    EndB->>Lane: LightSet(B, Green)
    Driver->>DeviceB: Enter(B)
    DeviceB->>EndB: Entered(B)
    EndB->>Lane: Entered(B)
    Driver->>DeviceA: Exit(B)
    DeviceA->>EndA: Exited(B)
    EndA->>Lane: Exited(B)
```

#### 3.2.1 One message through an actor

```mermaid
sequenceDiagram
    participant s as sender
    participant mb as mb : Mailbox
    participant a as a : Actor
    participant obs as obs : ActorObserver
    s->>mb: tell(m)
    Note over mb: waits while full,<br/>until room or stop
    loop until the run stops
        a->>mb: poll(at most the poll time)
        alt m arrived
            mb-->>a: m
            opt a timer expired before m arrived
                a->>obs: received(a, t)
                a->>a: onMessage(t)
            end
            a->>obs: received(a, m)
            a->>a: onMessage(m)
        else a timer expired
            a->>obs: received(a, t)
            a->>a: onMessage(t)
        end
    end
```
**Figure 10.** *UML sequence diagram of an actor's loop. `t` is the message of
the timer due first. A message that arrives during `onMessage` waits in the
mailbox.*

### 3.3 State machines

The end controllers and simulated devices below are each instantiated once
for A and once for B. `d` is the direction; `opposite(d)` is the other end.
All inputs for one end are serialized by its controller and device inboxes.

#### End controller (A or B)

```mermaid
stateDiagram-v2
    [*] --> Red
    Red --> Red: T1 Waiting(d) / send Request(d)
    TurningGreen --> TurningGreen: T1 Waiting(d) / send Request(d)
    Green --> Green: T1 Waiting(d) / send Request(d)
    TurningRed --> TurningRed: T1 Waiting(d) / send Request(d)
    Red --> Red: T2 Entered(d) or Exited(opposite(d)) / forward to coordinator
    TurningGreen --> TurningGreen: T2 Entered(d) or Exited(opposite(d)) / forward to coordinator
    Green --> Green: T2 Entered(d) or Exited(opposite(d)) / forward to coordinator
    TurningRed --> TurningRed: T2 Entered(d) or Exited(opposite(d)) / forward to coordinator
    Red --> TurningGreen: T3 Green(d) / send to device
    TurningGreen --> Green: T4 LightSet(d, Green) / acknowledge coordinator
    Green --> TurningRed: T5 Red(d) / send to device
    TurningRed --> Red: T6 LightSet(d, Red) / acknowledge coordinator
```

The end controller holds no lane-allocation state, only its view of its own
light. It forwards sensor events in inbox order; an exit is reported at the
destination end, so end `d` forwards `Exited(opposite(d))`. It passes a light
command to the device only from the state that command changes (`Green` from
`Red`, `Red` from `Green`), and sends `LightSet` to the coordinator only when
the device confirms the change under way. Every other message is ignored: a
light command or confirmation that does not fit the state, and any message
naming the other end, which a correctly wired system never sends. Its
decisions are a pure function in `domain` (`EndControllerDecision`, D4).

#### Simulated end device (A or B)

```mermaid
stateDiagram-v2
    [*] --> Red
    Red --> Red: T7 Arrive / send Waiting(d)
    Green --> Green: T7 Arrive / send Waiting(d)
    Green --> Green: T8 Enter, waitingCount > 0 / waitingCount--, send Entered(d)
    Red --> Red: T9 Enter / ignore
    Green --> Green: T9 Enter, waitingCount == 0 / ignore
    Red --> Red: T10 Exit(opposite(d)) / send Exited(opposite(d))
    Green --> Green: T10 Exit(opposite(d)) / send Exited(opposite(d))
    Red --> Green: T11 Green(d) / output Green(d), send LightSet
    Green --> Red: T12 Red(d) / output Red(d), send LightSet
```

`Arrive` events represent distinct vehicles and increment the device's
`waitingCount`. Drivers obey red; the simulated device ignores an `Enter`
input while red or when `waitingCount` is zero. A valid entry decrements that
count. An exit is reported at the destination end and includes the direction
from which the vehicle came.

#### Lane coordinator

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> OpeningA: T13 Request(A) / latch request, Green(A)
    Idle --> OpeningB: T13 Request(B) / latch request, Green(B)
    OpeningA --> OpeningA: T14 Request(A or B) / latch; on B, start OPPOSITE_REQUEST_HOLD
    OpeningB --> OpeningB: T14 Request(A or B) / latch; on A, start OPPOSITE_REQUEST_HOLD
    OpeningA --> ActiveA: T15 LightSet(A, Green), no B waiting
    OpeningB --> ActiveB: T15 LightSet(B, Green), no A waiting
    OpeningA --> HoldingA: T16 LightSet(A, Green), B waiting / if hold not started, start OPPOSITE_REQUEST_HOLD
    OpeningB --> HoldingB: T16 LightSet(B, Green), A waiting / if hold not started, start OPPOSITE_REQUEST_HOLD
    ActiveA --> ActiveA: T17 Request(A) / latch A
    ActiveB --> ActiveB: T17 Request(B) / latch B
    ActiveA --> HoldingA: T18 Request(B) / latch B, start OPPOSITE_REQUEST_HOLD
    ActiveB --> HoldingB: T18 Request(A) / latch A, start OPPOSITE_REQUEST_HOLD
    ActiveA --> ActiveA: T19 Entered(A), waiting > 0 / waiting--, inside++
    ActiveB --> ActiveB: T19 Entered(B), waiting > 0 / waiting--, inside++
    HoldingA --> HoldingA: T19 Entered(A), waiting > 0 / waiting--, inside++
    HoldingB --> HoldingB: T19 Entered(B), waiting > 0 / waiting--, inside++
    ClosingA --> ClosingA: T20 Entered(A) before red acknowledgement, waiting > 0 / waiting--, inside++
    ClosingB --> ClosingB: T20 Entered(B) before red acknowledgement, waiting > 0 / waiting--, inside++
    ActiveA --> ActiveA: T21 Exited(A), inside > 0 / inside--
    ActiveB --> ActiveB: T21 Exited(B), inside > 0 / inside--
    HoldingA --> HoldingA: T21 Exited(A), inside > 0 / inside--
    HoldingB --> HoldingB: T21 Exited(B), inside > 0 / inside--
    ClosingA --> ClosingA: T21 Exited(A), inside > 1 / inside--
    ClosingB --> ClosingB: T21 Exited(B), inside > 1 / inside--
    ClosingA --> ClosingA: T22 Exited(A) leaves inside == 0, red not acknowledged
    ClosingB --> ClosingB: T22 Exited(B) leaves inside == 0, red not acknowledged
    ClosingA --> ClosingA: T23 LightSet(A, Red), inside > 0 / latch red acknowledgement
    ClosingB --> ClosingB: T23 LightSet(B, Red), inside > 0 / latch red acknowledgement
    ClosingA --> ClearanceAB: T24 LightSet(A, Red), inside == 0 / start ALL_RED_CLEARANCE
    ClosingB --> ClearanceBA: T24 LightSet(B, Red), inside == 0 / start ALL_RED_CLEARANCE
    ClosingA --> ClearanceAB: T25 Exited(A) leaves inside == 0, red acknowledged / start ALL_RED_CLEARANCE
    ClosingB --> ClearanceBA: T25 Exited(B) leaves inside == 0, red acknowledged / start ALL_RED_CLEARANCE
    HoldingA --> HoldingA: T26 Request(A or B) / latch, do not restart timer
    HoldingB --> HoldingB: T26 Request(A or B) / latch, do not restart timer
    ClosingA --> ClosingA: T26 Request(A or B) / latch request
    ClosingB --> ClosingB: T26 Request(A or B) / latch request
    ClearanceAB --> ClearanceAB: T26 Request(A or B) / latch request
    ClearanceBA --> ClearanceBA: T26 Request(A or B) / latch request
    HoldingA --> ClosingA: T29 HoldExpired(A) / Red(A)
    HoldingB --> ClosingB: T29 HoldExpired(B) / Red(B)
    ClearanceAB --> OpeningB: T30 ClearanceExpired(B) / Green(B)
    ClearanceBA --> OpeningA: T30 ClearanceExpired(A) / Green(A)
    Idle --> Idle: T27 Exited(A or B), inside == 0 / ignore
    OpeningA --> OpeningA: T27 Exited(A or B), no matching car / ignore
    OpeningB --> OpeningB: T27 Exited(A or B), no matching car / ignore
    ActiveA --> ActiveA: T27 Exited(A or B), no matching car / ignore
    ActiveB --> ActiveB: T27 Exited(A or B), no matching car / ignore
    HoldingA --> HoldingA: T27 Exited(A or B), no matching car / ignore
    HoldingB --> HoldingB: T27 Exited(A or B), no matching car / ignore
    ClosingA --> ClosingA: T27 Exited(A or B), no matching car / ignore
    ClosingB --> ClosingB: T27 Exited(A or B), no matching car / ignore
    ClearanceAB --> ClearanceAB: T27 Exited(A or B), no matching car / ignore
    ClearanceBA --> ClearanceBA: T27 Exited(A or B), no matching car / ignore
    Idle --> Idle: T28 Entered(A or B) / ignore
    OpeningA --> OpeningA: T28 Entered(A or B) / ignore
    OpeningB --> OpeningB: T28 Entered(A or B) / ignore
    ActiveA --> ActiveA: T28 Entered(B) or waiting == 0 / ignore
    ActiveB --> ActiveB: T28 Entered(A) or waiting == 0 / ignore
    HoldingA --> HoldingA: T28 Entered(B) or waiting == 0 / ignore
    HoldingB --> HoldingB: T28 Entered(A) or waiting == 0 / ignore
    ClosingA --> ClosingA: T28 Entered(B) or waiting == 0 or red acknowledged / ignore
    ClosingB --> ClosingB: T28 Entered(A) or waiting == 0 or red acknowledged / ignore
    ClearanceAB --> ClearanceAB: T28 Entered(A or B) / ignore
    ClearanceBA --> ClearanceBA: T28 Entered(A or B) / ignore
```

Waiting counts are latched until entry. Requests from the active direction
are admitted while its light remains green; an opposite request is latched
and starts closing. An `Entered(d)` is accepted only while the matching
direction is active or before its red acknowledgement in `Closing(d)`.
Unmatched exits, entries with no waiting request, and entries after red are
ignored. An opposing request during `Opening(d)` or `Active(d)` starts the
hold timer once; subsequent requests do not restart it. The hold timer starts
at the first opposing request, so a green acknowledgement in `Opening(d)`
must arrive before `OPPOSITE_REQUEST_HOLD` expires; `MAX_HANDOFF_DELAY` is
shorter than that hold. If the opposite direction was already queued before a
new green handoff began, T16 starts a fresh hold when that green is
acknowledged. At `HoldExpired(d)`, the coordinator commands red and enters
`Closing(d)`. It remembers the red acknowledgement and in-tunnel count
independently; whichever arrives last starts the all-red timer. Only
`ClearanceExpired` starts the next green handoff. Requests received during
clearance are latched and the next direction is recalculated from the current
waiting counts: if both directions wait, the direction opposite the completed
batch goes next. A direction remains selected when it is the only one waiting.
If both wait, the opposite direction is served after the current batch. A
crashed actor stops the run instead of attempting recovery.

When the all-red clearance starts, a direction always waits: `Closing(d)` is
entered only from `Holding(d)`, which needs a request from `opposite(d)`, and
that direction cannot enter while the light is not its own. So the coordinator
never returns to `Idle` after its first request, and the decision function has
no branch for a clearance with no one waiting.

**Limitation: a hold that expires before the green is acknowledged.** The hold
timer starts at the first opposing request, possibly while `Opening(d)`. If its
`HoldExpired(d)` arrived before `LightSet(d, Green)`, it would be ignored there
(no transition), and T16 would not start the hold again, since it was already
started: the coordinator would stay in `Holding(d)` and the opposite direction
would wait for ever. This cannot happen under the assumption of section 2.4
that a green command in flight is acknowledged before `OPPOSITE_REQUEST_HOLD`
expires (`MAX_HANDOFF_DELAY` < `OPPOSITE_REQUEST_HOLD`); a design that did not
rely on it would latch the expiry in `Opening(d)` and close as soon as the
green is acknowledged.

### 3.4 Implementation modules and dependencies

Each module is a Java package under `pt.feup.tacs.tunnel`, named here by its
last part. The packages follow a ports-and-adapters (hexagonal)
architecture (D1): `domain` and `application` are the application
core, which defines its ports; `adapters` plug into them, and `launcher` starts
the application with its configuration. Every dependency points toward the
core. The components that fill the packages are designed in sections 3.1 to
3.3.

A **port** is a one-way, bounded message channel with a single operation, send:
an active object is reached by a port that `launcher` makes from its address in
the actor runtime (D9), and it never knows what is behind the ports it sends
into (D2). The bound belongs to what carries the messages, so a send may wait
while the channel is full.

#### Interactive command-line runner

`Main` starts the simulated system with `Config.defaults()` and accepts one
command per line: `arrive A|B`, `enter A|B`, `exit A|B`, `help`, or `quit`.
Command names and directions are case-insensitive. `exit A` reports that a
vehicle travelling from A left at end B. Invalid commands are reported and
the runner continues. `quit` or end-of-file stops the run and writes its event
log to the configured path; actor messages still pending at stop may be
dropped, as specified for the actor runtime. While the run goes on, every
event-log line is also printed as it is recorded (D18). The default log is
`target/events.log`, and the default speed factor is 1.

Figure 8 shows the main packages; Table 5 adds `application`'s subpackages.
Any dependency not allowed there is forbidden, and a test checks it (D5).

```mermaid
classDiagram
    direction TB
    class launcher {
        <<package>>
    }
    class adapters {
        <<package>>
    }
    class application {
        <<package>>
    }
    class domain {
        <<package>>
    }
    launcher ..> adapters : «use»
    launcher ..> application : «use»
    launcher ..> domain : «use»
    adapters ..> application : «use»
    adapters ..> domain : «use»
    application ..> domain : «use»
```
**Figure 8.** *UML package diagram of `pt.feup.tacs.tunnel`: a dashed arrow is
a dependency («use»). Packages are drawn as boxes with the «package»
stereotype, as Mermaid has no package shape.*

#### Table 5. Packages
| Package | Purpose | What belongs here | What never goes here | May use |
|---|---|---|---|---|
| `launcher` | launch: starts the application and holds its configuration | the configuration (times, device settings); creating the actor system, spawning the active objects and connecting them through their ports, stopping the run | logic of any kind | everything |
| `adapters` | adapter: everything that plugs into a port | what faces the world: the devices, active objects built on `application.actor` that receive through their inbox and send into the ports they are given at start. Here they are simulated (section 2.4); real drivers would replace them with no change in the core (D6) | controller decisions; any reference to `application`'s components | `domain`, `application.port`, `application.actor` |
| `application` | core: the controller's active objects, one class per concurrent component, including the coordinator that owns the shared resource | a class built on the actor runtime, with its state; it receives a message, passes it to its decision function, and does what was decided through its ports. Thin: no decisions of its own | decisions (they go in `domain`); knowledge of what is behind a port; any reference to an adapter | `domain`, `application.port`, `application.actor` |
| `application.actor` | core: the actor runtime, a self-contained library that knows nothing of the project (D3, D9) | what makes a component an active object (section 3.1.1): mailboxes, the base actor and its loop, its timers, starting and stopping; the stop flag, and the observer it reports deliveries and crashes to (D13). The only package with locks, `synchronized` and thread start and join | any type or decision of the problem; any class of the project's other packages; any log format | nothing (the JDK only) |
| `application.port` | core: the ports, how anything reaches or leaves the core | contracts only: the one-way bounded channel every message travels on (D2), whatever carries it (here the actor runtime; another transport could) | implementations, threads, decisions | nothing |
| `domain` | core: the controller's decisions, as pure logic | message types, states, decision functions (state, message → state, actions), the SPEC's times as named constants (the values used are given by `launcher`, D8): anything reviewable line by line against a state machine (D4) | threads, queues, clock, logging, I/O; anything that waits or has side effects | nothing |

**Where a new component goes.** Decisions in `domain`; the controller's
concurrent components in `application`; things of the world in `adapters`; new
kinds of crossing in `application.port`; thread and queue mechanics in
`application.actor`, and only generic ones (D9).

### 3.5 Summary of design decisions

#### Table 6. Design decisions
| # | Decision | Rationale | Serves |
|---|---|---|---|
| D1 | Ports and adapters (hexagonal): the core (`domain`, `application`) defines its ports, `adapters` plug into them, `launcher` starts the application with its configuration; every dependency points toward the core. | the core is reviewed and tested without knowing what the world is made of | architecture |
| D2 | A port is a one-way, bounded message channel; no request/response methods. | no component calls into another's thread; no queue grows without limit | architecture |
| D3 | One actor runtime, in `application.actor`, for every active object, core and adapters alike, with the stop flag they share; it knows nothing of tunnels, reports deliveries and crashes to an observer (D13), and is the only place with locks and thread handling (section 3.1.1). | concurrency is written and reviewed in one place; the core owns the concurrency model (active objects, inboxes, message loop), adapters only what faces the world | architecture |
| D4 | Decision functions live in `domain`, apart from the threads that run them. | reviewable against the state machines line by line, with no I/O, threads or clock | architecture |
| D5 | A test enforces the dependencies of Figure 8 and Table 5 with ArchUnit (pending the teachers' approval), matching `application` as its own package, not its subpackages. | the agent cannot break the architecture without a failing test | architecture |
| D6 | Devices are adapters, simulated here; the test driver plays the users through them. | real drivers replace them with no change in the core | architecture |
| D7 | Every message, internal ones included, is logged with its time. | the tests check the whole system, the protocol between components included | architecture |
| D8 | Times are parameters, given at start; the controller uses only the real clock. A faster run is given a speed factor: `launcher` divides every time it gives by it, and the event log multiplies its times back, so the log stays in real-system time. The actor runtime knows no speed. | the tests run faster with shorter times, against expected logs in real-system time (tracecheck); times are calibrated without changing the code | architecture |
| D9 | The actor runtime uses only the JDK, no class of the project; `launcher` makes ports from actors' addresses (`ref(id)::tell`). A test enforces it (D5). | ports may be carried by another transport; the runtime can move to its own Maven module | architecture |
| D10 | An actor extends an open base class, `Actor<T>`, and implements `onMessage`; the loop, its reports to the observer and the timers are the runtime's. | one small extension point; what every actor does alike is written once | D3, D7 |
| D11 | An actor's mailbox is created by the first `ref` or `spawn` of its `ActorId`; `tell` waits while it is full, until room or stop; the messages in flight in a cycle of actors are bounded by its design. Timers are the mailbox's wait time; the poll time only bounds how late the stop flag is seen. | actors are wired in any order with one `spawn` each; nothing is lost in a correct design; no second queue, timer thread or interrupt | architecture |
| D12 | Expired timers and waiting messages are handled by arrival time: an expiry goes before the messages that arrived after its deadline. | a busy mailbox cannot hold back a timeout (the worked example's loop could), and a message that came in time is not overtaken by a timeout | D11 |
| D13 | The actor runtime knows no log format: it reports every crash, and every delivery (an expired timer's included, on the actor's thread, before `onMessage`), to one `ActorObserver` per system. The event log is the project's, built on it (section 3.1). | the runtime stays minimal and reusable (D9); D7's "every message" stays in the loop, where no actor can forget it | D3, D7, D9 |
| D14 | The lane coordinator owns per-direction waiting counts and lane occupancy; after `OPPOSITE_REQUEST_HOLD`, it turns the current light red, waits for an empty lane and confirmed red, then holds both lights red for `ALL_RED_CLEARANCE` before granting green to the other end. | One owner serializes allocation; the red acknowledgement, empty-lane condition and all-red interval prevent overlapping greens and unsafe direction changes. | P1, P2 |
| D15 | Same-direction vehicles may share a green batch. An opposite-direction request starts a fixed hold; the batch closes when the current light turns red after the hold. If both directions wait, the opposite direction is served next. | Supports throughput while giving drivers time to respond to green and preventing starvation. | J2, A1, A2, P2 |
| D16 | Bounded response is conditional on the fixed hold, the current batch clearing and its red acknowledgement arriving within `MAX_CROSSING_TIME`, the all-red interval, and the new green acknowledgement within `MAX_HANDOFF_DELAY`. Actor/device crashes and unresponsive hardware are excluded from P2. | A response bound cannot be promised when a car or actuator never progresses. | P2, E1 |
| D17 | `Main` offers line-based `arrive`, `enter`, `exit`, `help` and `quit` commands, using the default configuration; invalid input is reported without ending the run, and EOF stops it. | Lets a user exercise the simulated system without exposing actors or adapters. | J1, J2 |
| D18 | The event log can stream each line, as it is recorded, to a thread-safe consumer given by `launcher`; `Main` prints them while the run goes on, and the file is still written whole after `stop()`. | A user at the command line sees the lights change live, not only after `quit`. | D7, D17 |
