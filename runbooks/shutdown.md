# When a show will not end

1. Stop submitting work. Call shutdown from outside the crew with a finite duration. BUSY means the crew lock was unavailable. PENDING can mean admission sealing, worker completion or the last return is outstanding.
2. Inspect the last row and the individual futures. If STOP is absent, the crew may have closed submissions before obtaining the dome lock. A subsequent shutdown can finish sealing. STOP with a positive count still requires returns.
3. Release any fixture latch you own. Interruptible scenes unwind through the return path. An uncooperative callback can remain alive. Never forge its return or reopen a stopped dome.
4. Make a bounded follow-up check after resolving the cause. If it still cannot finish, stop the disposable demo process. Preserve only synthetic rows, mode, JDK and failing test. Start a new dome.

FINISHED requires the tracked work to finish cleanup and the dome to drain. A cancelled future alone is insufficient. An interruption of the coordinator can leave shutdown partially complete.
