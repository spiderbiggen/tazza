# Design

## Decisions

### The same back stack for every size

The detail stays a screen on top of its list. A Navigation 3 scene shows the two together when the window is wide. So rotating or resizing keeps the place, and a phone does not change.

The list stays usable while the detail is the current screen. So with two panes, choosing another row replaces the detail instead of adding one, and a form that is opened from the list lies over both.

### No library for it

Material's adaptive library has a list and detail scene, with panes that can be resized and three levels. This needs two fixed panes, which is less code than its setup.

### The width of the window decides

Not the type of device: a tablet in split screen is as narrow as a phone. The limits are those of Material, 600 and 840 dp.
