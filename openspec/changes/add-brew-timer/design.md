# Design

## Context

See `proposal.md` for motivation. The mockups stop the timer at the recipe time and only then offer to log.

## Decisions

### The time follows from a moment, not from ticks

The saved state is the moment the timer was started and the seconds from before the last pause. The screen works out the rest, so the time is right after the app was in the background or was ended by the system. *Alternative:* count ticks, which stops with the app.

### The timer goes on after the recipe time

A drawdown often takes longer than planned, and that time is what the log is for. So the timer does not stop by itself, unlike in the mockups. Logging is offered when it is paused or the recipe time has passed.

### The steps travel in the navigation key

The key holds the plan with its steps, as Home showed it. The timer then needs no loading and works without a connection.

### What the scale should show

The weight of a step is what the scale shows at its end. In between, the screen lets it rise over the first 15 seconds of the step, or over the whole step when that is shorter, as in the mockups. A step without a weight keeps the last one.

## Risks / Trade-offs

- [Going back leaves the timer without asking] → Starting again is one tap, and a question costs a tap with wet hands.
