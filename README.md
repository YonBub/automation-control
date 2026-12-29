# Automation Control

Sound-design tools for reshaping automation in Bitwig Studio. Make a time selection on an automation lane, then drag it taller, ramp it, or warp its timing. It works on its own and does not need Easy-Bake-Automations.

**Built for:** Bitwig Studio 6.1.4 with BML dev.17. No other mods are needed.
<!-- Companion mod: [Easy-Bake-Automations](https://github.com/YonBub/Easy-Bake-Automations) -->

## Install

**Download:** get the ZIP from the Releases section of this GitHub page. Don't use the green **Code** button: that downloads the source, which Patchbay can't install.

You need macOS with Patchbay Mod Loader (BML 0.36.0-dev.17) and Bitwig Studio 6.1.4. This mod has been tested on that setup only.

1. Quit Bitwig Studio.
2. Start Patchbay (`BML.command`).
3. Go to **Mods**, click **Add Mod…** and choose the `automation-control` ZIP. Don't unpack it first.
4. Tick **Automation Control** and click **Load**. Patchbay starts Bitwig with the mod.

Start Bitwig from Patchbay each time you want the mod. To remove it, untick it.

## Quick start

1. Open an automation lane in the arranger.
2. Drag a **time selection** across the part of the lane you want to change.
3. Move the pointer over the selection. Handle lines appear where you can grab.
4. Drag, watch the preview, and release.

Each release is **one undo step** (Height, Ramp or Warp). Only points inside the selection change.

## The handles

Handles stay hidden until the pointer is over them.

| Handle | Where it is | Drag | What it does |
|---|---|---|---|
| **Height** (yellow) | Very top and bottom of the lane | Up or down | Makes the whole shape taller or shorter |
| **Ramp** (red) | Near the four corners, just inside the yellow lines | Up or down | Changes one end more than the other |
| **Warp** (white) | Middle of the selection | Left or right | Moves points in time |

If no handles appear, widen the selection or zoom in. Very narrow selections have no room for them.

## The buttons

The column on the right edge of the window holds five buttons. Hover for two seconds to see a button's name.

| Button | Colors | Starts as |
|---|---|---|
| **Warp** | Grey: linear. Orange: logarithmic. | Grey |
| **Strength** (dumbbell) | Green: gentle. Blue: moderate. Orange: strong. | Green |
| **Path** (four arrows) | Orange: Bunch. Green: Stretch. Blue: Overshoot. | Orange |
| **Clip** (scissors) | Orange: on. Grey: off. | On |
| **Mirror** (bouncing arrow) | Orange: on. Grey: off. | Off |

Click a button to switch it. The settings reset each time Bitwig starts.

## Height

Drag a yellow line **away from the middle of the lane** to make the shape taller, or **toward the middle** to make it shorter. Keep going past the middle and the shape flips upside down.

Height works from the **center line of the lane**, not from the middle of your shape.

### Clip on or off

With Path on Bunch or Stretch:

| Drag | Clip on | Clip off |
|---|---|---|
| Taller, shape not touching an edge | Grows from the center | Grows from the center |
| Taller, one end reaches an edge | That end flattens | That end holds, the other side keeps growing |
| Taller, shape fills the lane | Peaks keep flattening | The drag stops |
| Shorter | Shrinks toward the center | Shrinks toward the center |

**Clip off protects the shape. Clip on lets you flatten it on purpose.**

Example: a wave baked at 45% with its bottom on the floor of the lane. With Clip off, dragging taller keeps the bottom where it is and raises the top all the way to the ceiling. Shrinking always goes toward the center, so it lifts the bottom off the floor.

With Path on Overshoot, anything pushed past an edge is cut off (Clip on) or folded back in (Clip off).

## Ramp

Grab a red line on the **left** or **right**. That end moves, and the opposite end stays anchored. All points keep their places in time.

- **Warp grey (linear):** slides the values up or down, fully at the end you grabbed and fading in a straight line to nothing at the anchor. Good for tilting a whole shape.
- **Warp orange (logarithmic):** drag up to make the shape bigger toward the end you grabbed, or down to make it smaller. The size changes around the center line along a curve.

With Warp orange, **Strength** sets how much the curve bends, and **Path** sets which way it leans. Bunch and Overshoot keep the effect close to the end you grabbed. Stretch carries it further toward the anchor.

With Clip off (and Path on Bunch or Stretch), the drag stops before anything would flatten.

## Warp

Grab the middle of the selection and drag left or right. A white line shows where the middle point has moved. Point values don't change, only their timing.

- **Warp grey or orange** picks a linear or a logarithmic curve.
- **Strength** sets how hard the same drag pushes.

### Path

- **Bunch:** squeezes points toward the side you drag to. Both ends of the selection stay put.
- **Stretch:** the reverse of Bunch, also with both ends fixed. It pushes points away from the side you drag to. To undo a bunch by hand, switch to Stretch and drag the same distance to the same side.
- **Overshoot:** lets the shape run past the edge you drag toward. Strength sets how far: gentle up to one extra selection length, moderate two, strong three.

### What happens past the edge (Overshoot only)

| Clip | Mirror | Result |
|---|---|---|
| On | Either | Points past the edge are removed |
| Off | Off | They **wrap** around and come in from the other side |
| Off | On | They **bounce** back from the edge |

Folded points replace the original points in the stretch of time they cover. Undo brings everything back.

**Mirror only matters when Path is Overshoot and Clip is off.**

## Snapping

Warp follows Bitwig's own snap button. When snap is on, the **middle point** (the white line) lands on grid lines. The other points fall wherever the curve puts them, so they usually move less than your pointer does. Bitwig's usual snap-override key frees the drag.

## Things to try

- **Undo is your friend.** Try a drag, listen, and undo. Small changes in Strength or Path can sound very different.
- **Tilt a baked LFO** with a linear Ramp so it climbs over a few bars.
- **Fade an LFO in** with a logarithmic Ramp: grab the left side and drag down.
- **Speed up into a drop** by bunching a sine toward the right.
- **Build folded patterns** with Overshoot, Clip off and a strong Strength.
- **Flip a gate pattern** on an on/off lane: drag Height past the middle and every on becomes off.
- **A quirk worth knowing:** with Warp grey, Stretch can crowd points at one edge into a sharp spike. Use it, or turn Warp orange to avoid it.

## Good to know

- The tools work on a time selection. Selecting individual points with the pointer does not choose what gets changed.
- Handles act on one lane at a time.
- The button column sits at a fixed height on the right edge. Unusual window layouts may put other controls near it.
