# museum-queue-sim

A Java concurrency simulation of museum admission, occupancy limits and queue shutdown.

One seat is left in a fictional museum’s projection room. A guest waits while the current visitor hands back a pass. The projectionist opens the next show before the waiting thread can run. Who gets the seat?

Run this from the project root with a POSIX shell and JDK 21 or 23.

```sh
./examples/demo.sh TURNOVER
```

```text
1 1 OPEN 0 0 OPEN
2 1 TAKE 1 1 OPEN
3 1 CLOSE 0 1 DRAINING
4 1 GIVE 1 0 CLOSED
5 2 OPEN 0 0 OPEN
6 2 TAKE 2 1 OPEN
7 2 GIVE 2 0 OPEN
8 2 STOP 0 0 STOPPED
TURNOVER Stats[rounds=2, visits=2, peak=1]
```

Rows 3–5 happen under one lock. The original guest wakes to an open room with a free seat. Its request still belongs to round 1, so the guest goes home. A fresh request takes pass 2. The demo checks the rejected request separately because the trace records only state changes.

## Try two failures

| Command | Observable result |
| --- | --- |
| `./examples/demo.sh JAM` | The holder stalls. Close times out. STOP still shows one visitor. The interrupted callback returns the pass in the last row. |
| `./examples/demo.sh BLACKOUT` | The lamp throws during a visit. The harness checks the exception and the seat returns before STOP. |

## Follow a visit

```text
Crew.submit → Visit.run → Dome.enter → Projection.take
                  ↓                       ↓
            scene outside lock        ordered rows → Replay.verify
                  ↓                       ↑
            finally → Dome.leave → Projection.give
```

Read the [lifecycle](docs/lifecycle.md), [trace contract](docs/events.md) and [shutdown runbook](runbooks/shutdown.md). Start with the [turnover decision](docs/decisions/04.md) and its [failure experiment](docs/verification/04.md).

Run `./check.sh` for all twelve programs or `./check.sh Rounds` for the stale waiter. The scripts use temporary class directories. No network service is required.

This is an in-memory teaching model. A timeout bounds waiting under normal scheduling. It cannot preempt application code, bound operating system pauses or guarantee fairness. The trace grows for the life of the dome. Do not use the demo for real access control.

## Inspect a shutdown under contention

Run `./check.sh QueueClosure`. Two visitors keep their seats while 24 guests queue. Eight guests cancel. The 16 others must all learn that admission ended before either seat is returned. This makes a missing broadcast visible.

Run `./check.sh Coordinators` to see why an old drain cannot certify that a later round is empty. See the [coordinator decision](docs/decisions/11.md) and [queue evidence](docs/verification/12.md).
