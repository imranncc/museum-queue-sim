# Reading a projection

Each row records a one-based sequence, round, operation, pass number, occupied seats and resulting phase. OPEN starts a new round at zero. TAKE issues consecutive positive numbers across rounds. GIVE retires one active number. OPEN, CLOSE and STOP use zero in the pass column.

Replay consumes typed rows and the independently supplied seat limit. It derives each phase and count from operations. STOP may precede the last GIVE. Success requires terminal state and an empty active set. Illegal transitions identify the first offending row. A truncated yet valid prefix can instead report an unfinished session.

Rows omit waiting, denials, faults and identities. A balanced visit removed with consistent renumbering can escape replay. Check the completion count against submitted work and inspect the callback result separately. The printed summary is for humans.
