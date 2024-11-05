# Admission and turnover

| Starting phase | Operation | Result |
| --- | --- | --- |
| OPEN | enter | Issue a pass if a seat is available. Otherwise wait within the current round. |
| OPEN | drain with terminal false | DRAINING while occupied, otherwise CLOSED. |
| DRAINING | last return | CLOSED |
| CLOSED | reopen | OPEN with the next round number |
| OPEN with one holder | exchange | Close, return the last pass and reopen atomically. |
| Any phase | terminal drain | STOPPED permanently. Outstanding returns remain valid. |

The fair lock protects all state transitions and event appends. An admission belongs to the round observed after acquiring the lock. A request delayed before acquiring it can observe a later round. Waiting guests recheck both phase and round after every wakeup. Callbacks never hold the lock.

Durations are nonnegative and must fit a signed nanosecond count. Zero requests an immediate attempt. Admission reports ADMITTED, SEALED or TIMEOUT. Interrupted waits propagate to the caller. Returning a pass is unconditional cleanup and can wait for the lock.

Drain returns BUSY if it could not acquire the lock, PENDING if a holder remains at expiry, EMPTY when the observed round is empty, or SUPERSEDED if another coordinator already opened a later round. A sealed phase survives interruption. Reopen returns false on lock timeout and throws for a forbidden transition. No automatic reopening follows a timeout.
