package com.example.automationcompanion;

import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import bitwig.obf.iok;
import bitwig.obf.duG;
import bitwig.obf.dpl;
import bitwig.obf.eoY;
import bitwig.obf.eoZ;
import bitwig.obf.eox;
import bitwig.obf.bih;
import java.util.List;
import java.util.Map;
import bitwig.obf.qae;
import bitwig.obf.YvI;
import bitwig.obf.jRs;
import com.bitwig.ramona.core.oDc;
import com.bitwig.flt.document.core.master.IOJ;
import com.bitwig.flt.app.CHR;
import bitwig.obf.VB1;
import com.bitwig.flt.widget.core.timeline.DCf;
import bitwig.obf.yiy;
import bitwig.obf.GVR;
import bitwig.obf.PQT;
import bitwig.obf.DEl;
import bitwig.obf.hMP;
import bitwig.obf.dfo;
import bitwig.obf.epf;
import bitwig.obf.eoV;
import com.bitwig.base.geom.BZG;
import com.bitwig.base.geom.DlD;
import com.bitwig.base.geom.tfK;
import com.bitwig.graphics.SYo;
import com.bitwig.flt.widget.core.timeline.myn;
import com.bitwig.flt.widget.core.timeline.wUk;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

// Temporary test for the guide lines. Remove before release.
// The Log Warp button, the separator and the press and release hooks are the real cursor-column button.
public final class GuideLines {
    static final Bml.Mod MOD = Bml.mod("automation-control");

    // Guide lines: session only, starts off on every launch.

    // Every lane the paint hook has seen, so a toggle can repaint them all at once.
    private static final Set<myn> LANES = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<myn, Integer> LANE_FRAME = new WeakHashMap<>();
    static volatile int paintFrame = 0;
    static List<myn> liveLanes() {
        List<myn> out = new ArrayList<>();
        for (myn lane : new ArrayList<>(LANES)) {
            Integer f = LANE_FRAME.get(lane);
            if (f != null) {
                out.add(lane);
            }
        }
        return out;
    }

    // Button geometry, in window units from the top and from the right edge.
    private static final double BTN_Y = 585;
    private static final double BTN_SIZE = 24;
    private static final double CENTRE_FROM_RIGHT = 35;

    // The window width, set on each window paint, used by the press hit test.
    private static volatile double windowW = 0;
    // Whether the mouse is over the button, for the white hover outline.
    private static volatile boolean hovered = false;

    // A press the button took: its release is taken too.
    private static volatile boolean swallowRelease = false;

    // Session only: Log Warp starts off on every launch.
    private static volatile boolean logWarpOn = false;
    // The window, kept from the paint pass, so a toggle can ask it to redraw.
    private static volatile duG lastWindow = null;

    static boolean logWarp() {
        return logWarpOn;
    }

    static void toggleLogWarp() {
        logWarpOn = !logWarpOn;
    }

    // Height handles: four squares on a lane with a time selection, top and bottom, left and right of centre.
    // Dragging a handle scales the lane's points around its centre line, with a live preview. Nothing is written yet.
    static volatile boolean dragging = false;
    static volatile String lastMoveState = "";
    static volatile boolean sawBitwigDrag = false;
    static volatile myn dragLane = null;
    static volatile myn hoverLane = null;
    static volatile int hoverLine = -1;
    static volatile boolean warpMode = false;
    static volatile boolean rampDrag = false;
    static volatile int rampSide = 0; // 0 = left side moves, 1 = right side moves
    // Strength level for the warp: 0 gentle, 1 moderate, 2 strong.
    static volatile int strengthLevel = 0;
    // Bunching (squeeze) or stretching (its inverse). Bunching is the default, as before.
    // 0 = bunch (default), 1 = stretch, 2 = overshoot.
    static volatile int squeezeMode = 0;
    // Hover label state: the cell under the pointer and when it was entered.
    static volatile int hoverCell = -1;
    static volatile long hoverSince = 0;
    static volatile boolean clipOn = true;
    static volatile boolean mirrorOn = false;
    static final double[] LOG_C = {1.0, 2.0, 3.0};
    static final double[] LIN_C = {0.3, 0.6, 0.9};
    static volatile double dragStartY = 0;
    static volatile double dragK = 1;

    // Returns {cx, gap, size, inset, laneH, unit, s0, s1}, or null when the handles should be hidden.
    // Returns {cx, zone, size, inset, laneH, unit, s0, s1, leftA, leftB, rightA, rightB}, or null to hide.
    // The grab segments run from the warp zone (centre) out to the corner zone on each side.
    // Returns {cx, zone, size, inset, laneH, unit, s0, s1, leftA, leftB, rightA, rightB}, or null to hide.
    // The lines sit at the lane's very top and bottom, half a line thickness in, so they reach the full value range.
    static double[] handleGeometry(myn lane) {
        try {
            if (!lane.my_() || !lane.mC_().UNj()) {
                return null;
            }
            if (!(lane instanceof DCf row) || row.ma_() == VB1.cfM) {
                return null; // only the lane in the time selection gets handles
            }
            bih sel = lane.tSS();
            double s0 = Math.min(sel.E3(), sel.eLY());
            double s1 = Math.max(sel.E3(), sel.eLY());
            double x0 = lane.r_(s0);
            double x1 = lane.r_(s1);
            double cx = (x0 + x1) / 2;
            double unit = lane.eLY(100L) / 100.0;
            double laneH = lane.yiX();
            double half = (x1 - x0) / 2;
            double zone = Math.min(3 * 12 * unit, half / 3); // three cursor widths, shrinking when narrow
            double leftB = cx - zone, rightA = cx + zone;
            if (leftB - x0 < 4 * unit || x1 - rightA < 4 * unit) {
                return null;
            }
            double inset = Math.max(1, unit) / 2;
            double rampOff = 12 * unit; // ramp line sits this far inside the Height line
            // Height runs from the lane edge to the warp zone; ramp boxes take the outer corner zone.
            return new double[] {cx, zone, 10 * unit, inset, laneH, unit, s0, s1,
                x0, leftB, rightA, x1,
                x0, x0 + zone, x1 - zone, x1, rampOff};
        } catch (Throwable t) {
            return null;
        }
    }

    // The lane's top-left corner in window coordinates, so window presses can be mapped to the lane.
    static double[] localOrigin(myn lane) {
        try {
            BZG o = lane.ihs();
            return new double[] {o.FzB(), o.hUR()};
        } catch (Throwable t) {
            return new double[] {0, 0};
        }
    }

    // A point inside one of the grab segments, within a few units of the top or bottom edge.
    // Which line the point is on: 0 and 1 for the top (left and right), 2 and 3 for the bottom; -1 for none.
    static int hitLine(double[] g, double lx, double ly) {
        double inset = g[3], laneH = g[4], pad = 6 * g[5], off = g[16];
        if (ly < 0 || ly > laneH) {
            return -1; // only the lane under the pointer can respond
        }
        double[][] hSegs = {{g[8], g[9]}, {g[10], g[11]}};
        double[][] rSegs = {{g[12], g[13]}, {g[14], g[15]}};
        int best = -1;
        double bestD = pad + 1e-9;
        for (int b = 0; b < 2; b++) {
            for (int s = 0; s < 2; s++) {
                int idx = b * 2 + s;
                double yH = b == 0 ? inset : laneH - inset;
                double yR = b == 0 ? inset + off : laneH - inset - off;
                if (lx >= hSegs[s][0] && lx <= hSegs[s][1] && Math.abs(ly - yH) < bestD) {
                    bestD = Math.abs(ly - yH);
                    best = idx;
                }
                if (lx >= rSegs[s][0] && lx <= rSegs[s][1] && Math.abs(ly - yR) < bestD) {
                    bestD = Math.abs(ly - yR);
                    best = 5 + idx;
                }
            }
        }
        return best; // 0 to 3: Height lines; 5 to 8: ramp lines; the nearer line wins
    }

    static boolean hitHandle(double[] g, double lx, double ly) {
        return hitLine(g, lx, ly) >= 0;
    }

    // Invisible at rest. While dragging, the orange preview shows. On hover, white lines show on the bands.
    // Invisible at rest. On hover, only the line under the pointer shows. During a drag, all four show with the preview.
    static void drawHeightHandles(myn lane, SYo canvas) {
        try {
            double[] g = handleGeometry(lane);
            if (g == null) {
                return;
            }
            canvas.qoU();
            if (dragging && dragLane == lane) {
                if (rampDrag) {
                    drawRampPreview(lane, canvas, g);
                } else if (warpMode) {
                    drawWarpPreview(lane, canvas, g);
                } else {
                    drawPreview(lane, canvas, g);
                    drawLines(canvas, g, -1);
                }
            } else if (lane == hoverLane && hoverLine == 4) {
                iok white = new iok(1f, 1f, 1f, 1f);
                canvas.nVd();
                canvas.MRY(g[0], 0);
                canvas.cfM(g[0], g[4]);
                canvas.MRY(white);
                canvas.IwV(2 * g[5]);
                canvas.hbP();
            } else if (lane == hoverLane && hoverLine >= 5) {
                drawRampLine(canvas, g, hoverLine - 5);
            } else if (lane == hoverLane && hoverLine >= 0) {
                drawLines(canvas, g, hoverLine);
            }
            canvas.ucQ();
        } catch (Throwable t) {
            MOD.log("height handles failed: " + t);
        }
    }

    // Draws the white lines: one of them (only >= 0), or all four (only < 0).
    static void drawRampLine(SYo canvas, double[] g, int idx) {
        double inset = g[3], laneH = g[4], unit = g[5], off = g[16];
        int b = idx / 2, s = idx % 2;
        double y = b == 0 ? inset + off : laneH - inset - off;
        double[] seg = s == 0 ? new double[] {g[12], g[13]} : new double[] {g[14], g[15]};
        iok ramp = new iok(1f, 0.18f, 0.24f, 1f); // sharp red
        canvas.nVd();
        canvas.MRY(seg[0], y);
        canvas.cfM(seg[1], y);
        canvas.MRY(ramp);
        canvas.IwV(2 * unit);
        canvas.hbP();
    }

    static void drawLines(SYo canvas, double[] g, int only) {
        double inset = g[3], laneH = g[4], unit = g[5];
        double[][] segs = {{g[8], g[9]}, {g[10], g[11]}};
        iok yellow = new iok(1f, 0.85f, 0.15f, 1f);
        for (int line = 0; line < 4; line++) {
            if (only >= 0 && line != only) {
                continue;
            }
            double y = line < 2 ? inset : laneH - inset;
            double[] seg = segs[line % 2];
            canvas.nVd(); // a new path
            canvas.MRY(seg[0], y); // move to
            canvas.cfM(seg[1], y); // line to
            canvas.MRY(yellow); // stroke colour
            canvas.IwV(2 * unit); // line width
            canvas.hbP(); // stroke
        }
    }

    // The live preview: the lane's points at the current scale, drawn as an orange line.
    // Lanes store values in their own units (Filter Frequency runs well past 1), each with
    // its own minimum and maximum. All tool maths is done on the 0..1 height between them.
    static double level(PQT pts, dfo d) {
        return pts.bS_() instanceof bitwig.obf.aN || discrete(pts) ? pts.bS_().cfM(d) : d.tp2();
    }

    // The reverse: a 0..1 height back to the lane's own units.
    static double stored(PQT pts, double level) {
        if (pts.bS_() instanceof bitwig.obf.aN range) {
            return range.wGc() + level * (range.qoU() - range.wGc());
        }
        return discrete(pts) ? choice(pts, level).tp2() : level;
    }

    // On/off, list-choice and whole-number lanes: their values can only be certain steps.
    private static boolean discrete(PQT pts) {
        var type = pts.bS_();
        return type instanceof bitwig.obf.aI || type instanceof bitwig.obf.aX || type instanceof bitwig.obf.bd;
    }

    // An unattached point made by the lane itself, so Bitwig picks the step for a height.
    private static dfo choice(PQT pts, double level) {
        return pts.bS_().cfM(0.0, Math.max(0, Math.min(1, level)), jRs.MRY, 0.0);
    }

    // The height a value will really land on, for previews.
    private static double landed(PQT pts, double level) {
        return discrete(pts) ? level(pts, choice(pts, level)) : level;
    }

    static void drawPreview(myn lane, SYo canvas, double[] g) {
        if (lane.kIh() instanceof yiy own) {
            GVR auto = own.LaE();
            PQT pts = auto == null ? null : auto.tSS();
            if (pts == null) {
                return;
            }
            double laneH = g[4], unit = g[5], s0 = g[6], s1 = g[7];
            double thick = Math.max(1, unit);
            boolean first = true;
            double[] sp = span(pts, s0, s1);
            for (Object o : pts.cfM()) {
                if (o instanceof hMP p && o instanceof dfo d) {
                    double t = p.x3t();
                    if (t < s0 || t > s1) {
                        continue;
                    }
                    double v = landed(pts, stretched(level(pts, d), dragK, sp));
                    double x = lane.r_(t);
                    double y = (1 - v) * (laneH - thick);
                    if (first) {
                        canvas.nVd(); // a new path
                        canvas.MRY(x, y); // move to
                        first = false;
                    } else {
                        canvas.cfM(x, y); // line to
                    }
                }
            }
            if (!first) {
                canvas.MRY(new iok(1f, 0.55f, 0.13f, 1f)); // orange stroke
                canvas.IwV(1.5 * unit);
                canvas.hbP(); // stroke
            }
        }
    }

    // The centre grab: a band across the selection's centre, inside the lane.
    static boolean hitWarp(double[] g, double lx, double ly) {
        double cx = g[0], laneH = g[4], pad = 6 * g[5];
        return Math.abs(lx - cx) <= pad && ly >= 0 && ly <= laneH;
    }

    // The warp amount from the mouse's offset from centre, signed and capped.
    // Overshoot length allowed past the far edge, in selection lengths: gentle 1 (one fold), moderate 2, strong 3.
    static final double[] OVERSHOOT_CAP = {1.0, 2.0, 3.0};

    static double warpAmount(double cx, double half, double mx) {
        double w = (mx - cx) / half;
        double cap = squeezeMode == 2 ? OVERSHOOT_CAP[strengthLevel] : 0.9;
        return Math.max(-1, Math.min(1, w)) * cap;
    }

    // Maps a time through the warp. Log on: a logarithmic curve. Log off: a linear power curve.
    // Positive amounts squeeze toward the right edge. Strength comes from the strength level.
    // Height fold: clip on cuts at the edge; clip off wraps, or reflects when mirror is on.
    static double foldValue(double v) {
        if (v >= 0 && v <= 1) {
            return v;
        }
        if (clipOn) {
            return Math.max(0, Math.min(1, v));
        }
        if (mirrorOn) {
            double m = ((v % 2) + 2) % 2;
            return m > 1 ? 2 - m : m;
        }
        return ((v % 1) + 1) % 1;
    }

    static double stretchShape(double x, double a) {
        if (logWarpOn) {
            double k = Math.exp(LOG_C[strengthLevel] * a) - 1;
            double L = Math.log(1 + k);
            return (Math.exp(x * L) - 1) / k;
        }
        double p = Math.max(0.05, 1 - LIN_C[strengthLevel] * a);
        return Math.pow(x, 1 / p);
    }

    static double warpTime(double t, double s0, double s1, double w) {
        double span = s1 - s0;
        if (span <= 0 || Math.abs(w) < 1e-6) {
            return t;
        }
        double u = (t - s0) / span;
        double a = Math.abs(w);
        double un;
        if (squeezeMode == 2) {
            double sc = 1 + a;
            un = w >= 0 ? stretchShape(u, a) * sc : 1 - stretchShape(1 - u, a) * sc;
            if (un < 0 || un > 1) {
                if (clipOn) {
                    return Double.NaN;
                }
                if (mirrorOn) {
                    double m = ((un % 2) + 2) % 2;
                    un = m > 1 ? 2 - m : m;
                } else {
                    un = ((un % 1) + 1) % 1;
                }
            }
            return s0 + span * un;
        }
        if (logWarpOn) {
            double k = Math.exp(LOG_C[strengthLevel] * a) - 1;
            double L = Math.log(1 + k);
            if (squeezeMode == 0) {
                un = w >= 0 ? Math.log(1 + k * u) / L : 1 - Math.log(1 + k * (1 - u)) / L;
            } else {
                un = w >= 0 ? (Math.exp(u * L) - 1) / k : 1 - (Math.exp((1 - u) * L) - 1) / k;
            }
        } else {
            double p = Math.max(0.05, 1 - LIN_C[strengthLevel] * a);
            double e = squeezeMode == 0 ? p : 1 / p;
            un = w >= 0 ? Math.pow(u, e) : 1 - Math.pow(1 - u, e);
        }
        return s0 + span * un;
    }

    // The live warp preview: the points at their warped times, as an orange line.
    static void drawWarpPreview(myn lane, SYo canvas, double[] g) {
        try {
            drawWarpPreviewInner(lane, canvas, g);
            // The centre line travels with the point that started at the centre of the selection.
            double mid = warpTime((g[6] + g[7]) / 2, g[6], g[7], dragK);
            if (!Double.isNaN(mid)) { // NaN once overshoot has clipped it away
                double x = lane.r_(mid);
                canvas.nVd();
                canvas.MRY(x, 0);
                canvas.cfM(x, g[4]);
                canvas.MRY(new iok(1f, 1f, 1f, 1f));
                canvas.IwV(2 * g[5]);
                canvas.hbP();
            }
        } catch (Throwable t) {
            MOD.log("warp preview error: " + t);
        }
    }

    private static void strokeRun(SYo canvas, double unit) {
        canvas.MRY(new iok(1f, 0.55f, 0.13f, 1f));
        canvas.IwV(1.5 * unit);
        canvas.hbP();
    }

    static void drawWarpPreviewInner(myn lane, SYo canvas, double[] g) {
        if (!(lane.kIh() instanceof yiy own)) {
            return;
        }
        GVR auto = own.LaE();
        PQT pts = auto == null ? null : auto.tSS();
        if (pts == null) {
            return;
        }
        double laneH = g[4], unit = g[5], s0 = g[6], s1 = g[7];
        double thick = Math.max(1, unit);
        boolean first = true;
        double prevWt = Double.NaN;
        for (Object o : pts.cfM()) {
            if (o instanceof hMP p && o instanceof dfo d) {
                double t = p.x3t();
                if (t < s0 || t > s1) {
                    continue;
                }
                double wt = warpTime(t, s0, s1, dragK);
                if (Double.isNaN(wt)) {
                    continue;
                }
                double x = lane.r_(wt);
                double y = (1 - level(pts, d)) * (laneH - thick);
                boolean jump = !Double.isNaN(prevWt) && Math.abs(wt - prevWt) > 0.5 * (s1 - s0);
                if (first || jump) {
                    if (!first) {
                        strokeRun(canvas, unit);
                    }
                    canvas.nVd();
                    canvas.MRY(x, y);
                    first = false;
                } else {
                    canvas.cfM(x, y);
                }
                prevWt = wt;
            }
        }
        if (!first) {
            canvas.MRY(new iok(1f, 0.55f, 0.13f, 1f));
            canvas.IwV(1.5 * unit);
            canvas.hbP();
        }
    }

    // Writes the warped times as one undo step named "Warp": remove the points, then insert them at their new times.
    // True when a point's warped position passes the far edge, before any fold is applied.
    static boolean overshoots(double t, double s0, double s1, double w) {
        double span = s1 - s0;
        double u = (t - s0) / span;
        double a = Math.abs(w);
        double sc = 1 + a;
        double raw = w >= 0 ? stretchShape(u, a) * sc : 1 - stretchShape(1 - u, a) * sc;
        return raw < 0 || raw > 1;
    }

    static void commitWarp(myn lane, double w) {
        if (!(lane.kIh() instanceof yiy own)) {
            return;
        }
        double[] g = handleGeometry(lane);
        if (g == null) {
            return;
        }
        double s0 = g[6], s1 = g[7];
        CHR.Grk().runAtEndOfCurrentEvent(() -> {
            IOJ change = null;
            try {
                if (!(own.MYI().cc_() instanceof oDc document)) {
                    MOD.log("warp commit: document not found");
                    return;
                }
                change = new IOJ();
                if (!change.cfM(document, "Warp")) {
                    change = null;
                    MOD.log("warp commit: undo step not started");
                    return;
                }
                GVR auto = own.LaE();
                PQT pts = auto == null ? null : auto.tSS();
                if (pts == null) {
                    return;
                }
                List<double[]> keep = new ArrayList<>();
                List<hMP> gone = new ArrayList<>();
                for (Object o : new ArrayList<>(pts.cfM())) {
                    if (o instanceof hMP p && o instanceof dfo d && p.x3t() >= s0 && p.x3t() <= s1) {
                        keep.add(new double[] {p.x3t(), level(pts, d), p.dS_()}); // insert takes 0..1
                        gone.add(p);
                    }
                }
                for (hMP p : gone) {
                    pts.cfM((qae) p);
                }
                List<double[]> mapped = new ArrayList<>();
                for (double[] e : keep) {
                    double nt = warpTime(e[0], s0, s1, w);
                    if (Double.isNaN(nt)) {
                        continue;
                    }
                    boolean folded = squeezeMode == 2 && !clipOn && overshoots(e[0], s0, s1, w);
                    mapped.add(new double[] {nt, e[1], e[2], folded ? 1 : 0});
                }
                // Folded points replace any original point that falls inside the span they cover.
                List<Double> foldTimes = new ArrayList<>();
                for (double[] m : mapped) {
                    if (m[3] == 1) {
                        foldTimes.add(m[0]);
                    }
                }
                Collections.sort(foldTimes);
                List<double[]> survivors = new ArrayList<>();
                for (double[] m : mapped) {
                    boolean covered = false;
                    if (m[3] == 0) {
                        for (int i = 0; i + 1 < foldTimes.size(); i++) {
                            double a = foldTimes.get(i), b = foldTimes.get(i + 1);
                            if (m[0] >= a && m[0] <= b) {
                                covered = true;
                                break;
                            }
                        }
                    }
                    if (!covered) {
                        survivors.add(m);
                    }
                }
                var factory = pts.bS_();
                for (double[] e : survivors) {
                    double nt = e[0];
                    var point = pts.cfM(nt, e[1], jRs.MRY, 0.0, factory);
                    int index = pts.Hnt(nt, false);
                    pts.Hnt((YvI) point, index);
                    pts.MRY((qae) point);
                    if (point instanceof DEl q) {
                        q.MRY(e[2]);
                    }
                }
                lane.qlO();
                if (lastWindow != null) {
                    lastWindow.sTD();
                }
            } catch (Throwable t) {
                MOD.log("warp commit failed: " + t);
            } finally {
                if (change != null) {
                    try {
                        change.MRY();
                    } catch (Throwable t) {
                        MOD.log("undo step finish failed: " + t);
                    }
                }
            }
        });
    }

    // A press on a handle starts a drag on that lane only.
    // Ramp: the moving side shifts its points; the opposite side is the anchor.
    // Falloff weight for a ramp point: 1 at the moving side, 0 at the anchor.
    // Log off: straight. Log on: bunch (squeeze 0 or 2) leans toward the moving side, stretch (1) toward the anchor.
    static double rampWeight(double t, double s0, double s1, int side) {
        double u = (t - s0) / (s1 - s0);
        double x = side == 0 ? u : 1 - u; // distance from the moving side
        if (!logWarpOn) {
            return 1 - x;
        }
        double k = Math.exp(LOG_C[strengthLevel]) - 1;
        double L = Math.log(1 + k);
        if (squeezeMode == 1) {
            return 1 - (Math.exp(x * L) - 1) / k;
        }
        return 1 - Math.log(1 + k * x) / L;
    }

    static double rampValue(double v, double t, double s0, double s1, double d, int side) {
        double wgt = rampWeight(t, s0, s1, side);
        if (logWarpOn) {
            return 0.5 + (v - 0.5) * (1 + d * wgt);
        }
        return v + d * wgt;
    }

    // Overshoot folds by the clip and mirror rules; the other modes stop at the range.
    static double rampFinal(double v) {
        if (squeezeMode == 2) {
            return foldValue(v);
        }
        return Math.max(0, Math.min(1, v));
    }

    // Lowest and highest selected point, as 0..1 heights.
    static double[] span(PQT pts, double s0, double s1) {
        double lo = 1, hi = 0;
        for (Object o : pts.cfM()) {
            if (o instanceof hMP p && o instanceof dfo d && p.x3t() >= s0 && p.x3t() <= s1) {
                double v = level(pts, d);
                lo = Math.min(lo, v);
                hi = Math.max(hi, v);
            }
        }
        return new double[] {lo, hi};
    }

    // Stretches a height by f around the lane's centre. Under the range rule, when one end of the
    // wave reaches an edge it stays there and the growth goes to the other side, so nothing flattens.
    static double stretched(double v, double f, double[] span) {
        double out = 0.5 + (v - 0.5) * f;
        if (clipOn || squeezeMode == 2) {
            return rampFinal(out);
        }
        double a = 0.5 + (span[0] - 0.5) * f, b = 0.5 + (span[1] - 0.5) * f;
        double shift = Math.max(0, -Math.min(a, b)) - Math.max(0, Math.max(a, b) - 1);
        return Math.max(0, Math.min(1, out + shift));
    }

    // Range rule (bunch and stretch with clip off): a stretch stops when the wave fills the lane;
    // a straight ramp (which slides points) stops when the first point reaches an edge.
    static double limitDrag(myn lane, double[] g, double k, boolean ramp) {
        if (clipOn || squeezeMode == 2 || !(lane.kIh() instanceof yiy own)) {
            return k;
        }
        GVR auto = own.LaE();
        PQT pts = auto == null ? null : auto.tSS();
        if (pts == null) {
            return k;
        }
        double s0 = g[6], s1 = g[7];
        double[] sp = span(pts, s0, s1);
        double full = sp[1] - sp[0] > 1e-9 ? 1 / (sp[1] - sp[0]) : Double.MAX_VALUE; // largest stretch that fits
        if (!ramp) {
            return Math.max(-full, Math.min(full, k));
        }
        double min = -Double.MAX_VALUE, max = Double.MAX_VALUE;
        for (Object o : pts.cfM()) {
            if (!(o instanceof hMP p && o instanceof dfo d) || p.x3t() < s0 || p.x3t() > s1) {
                continue;
            }
            double w = rampWeight(p.x3t(), s0, s1, rampSide);
            if (w < 1e-9) {
                continue; // the anchored end does not move
            }
            if (logWarpOn) { // stretch factor 1 + k * w
                max = Math.min(max, (full - 1) / w);
                min = Math.max(min, (-full - 1) / w);
            } else { // v + k * w
                double v = level(pts, d);
                max = Math.min(max, Math.max(0, 1 - v) / w);
                min = Math.max(min, -Math.max(0, v) / w);
            }
        }
        return Math.max(min, Math.min(max, k));
    }

    static void drawRampPreview(myn lane, SYo canvas, double[] g) {
        try {
            if (!(lane.kIh() instanceof yiy own)) {
                return;
            }
            GVR auto = own.LaE();
            PQT pts = auto == null ? null : auto.tSS();
            if (pts == null) {
                return;
            }
            double laneH = g[4], unit = g[5], s0 = g[6], s1 = g[7];
            double thick = Math.max(1, unit);
            boolean first = true;
            iok ramp = new iok(1f, 0.18f, 0.24f, 1f);
            double[] sp = span(pts, s0, s1);
            for (Object o : pts.cfM()) {
                if (o instanceof hMP p && o instanceof dfo d) {
                    double t = p.x3t();
                    if (t < s0 || t > s1) {
                        continue;
                    }
                    double v = logWarpOn
                            ? stretched(level(pts, d), 1 + dragK * rampWeight(t, s0, s1, rampSide), sp)
                            : rampFinal(rampValue(level(pts, d), t, s0, s1, dragK, rampSide));
                    v = landed(pts, v);
                    double x = lane.r_(t);
                    double y = (1 - v) * (laneH - thick);
                    if (first) {
                        canvas.nVd();
                        canvas.MRY(x, y);
                        first = false;
                    } else {
                        canvas.cfM(x, y);
                    }
                }
            }
            if (!first) {
                canvas.MRY(ramp);
                canvas.IwV(1.5 * unit);
                canvas.hbP();
            }
        } catch (Throwable t) {
            MOD.log("ramp preview failed: " + t);
        }
    }


    static void commitRamp(myn lane, double d, int side) {
        if (!(lane.kIh() instanceof yiy own)) {
            return;
        }
        double[] g = handleGeometry(lane);
        if (g == null) {
            return;
        }
        double s0 = g[6], s1 = g[7];
        CHR.Grk().runAtEndOfCurrentEvent(() -> {
            IOJ change = null;
            try {
                if (!(own.MYI().cc_() instanceof oDc document)) {
                    MOD.log("ramp commit: document not found");
                    return;
                }
                change = new IOJ();
                if (!change.cfM(document, "Ramp")) {
                    change = null;
                    MOD.log("ramp commit: undo step not started");
                    return;
                }
                GVR auto = own.LaE();
                PQT pts = auto == null ? null : auto.tSS();
                if (pts == null) {
                    MOD.log("ramp commit: no point curve");
                    return;
                }
                double[] sp = span(pts, s0, s1);
                for (Object o : pts.cfM()) {
                    if (o instanceof hMP p && o instanceof dfo dd && p.x3t() >= s0 && p.x3t() <= s1) {
                        double v = logWarpOn
                                ? stretched(level(pts, dd), 1 + d * rampWeight(p.x3t(), s0, s1, side), sp)
                                : rampFinal(rampValue(level(pts, dd), p.x3t(), s0, s1, d, side));
                        dd.cfM(stored(pts, v), pts.bS_());
                    }
                }
            } catch (Throwable t) {
                MOD.log("ramp commit failed: " + t);
            } finally {
                if (change != null) {
                    try {
                        change.MRY();
                    } catch (Throwable t) {
                        MOD.log("undo step finish failed: " + t);
                    }
                }
            }
        });
    }

    static void handlePress(double x, double y) {
        endDrag("new press");
        for (myn lane : liveLanes()) {
            double[] g = handleGeometry(lane);
            if (g == null) {
                continue;
            }
            double[] o = localOrigin(lane);
            double lx = x - o[0], ly = y - o[1];
            int h = hitLine(g, lx, ly);
            if (h >= 5) {
                rampDrag = true;
                rampSide = (h - 5) % 2;
                warpMode = false;
                dragging = true;
                dragLane = lane;
                dragStartY = ly;
                dragK = 0;
                lane.qlO();
                return;
            }
            if (h >= 0 || hitWarp(g, lx, ly)) {
                warpMode = h < 0;
                dragging = true;
                dragLane = lane;
                dragStartY = ly;
                dragK = warpMode ? 0 : 1;
                lane.qlO();
                return;
            }
        }
    }

    // Moving the mouse during a drag: the scale is the distance from the centre line, against the start.
    // Moving the mouse: when not dragging, tracks which lane's band is under the pointer, for the hover lines.
    // While dragging, the scale is the distance from the centre line, against the start.
    // Moving the mouse: when not dragging, tracks which line is under the pointer, for the hover line.
    // While dragging, the scale is the distance from the centre line, against the start.
    // Modifier keys of the latest mouse move, so Bitwig's snap-override key works for us too.
    private static volatile eoV moveMods = null;

    // Warp follows Bitwig's grid snap: the point that starts at the centre of the selection lands on
    // grid lines. Of the warp amounts that put it on a line (or leave it at rest), this returns the
    // one closest to the cursor's amount. Ucl(0) is the grid alone, without relative or object snapping.
    static double snapWarp(myn lane, double[] g, double raw) {
        try {
            boolean override = moveMods != null && moveMods.cfM(); // Bitwig's snap-override key
            if (!lane.XBs() || override) {
                return raw;
            }
            var grid = lane.Ucl(0.0);
            if (grid == null) {
                return raw;
            }
            double s0 = g[6], s1 = g[7], mid = (s0 + s1) / 2;
            double cap = squeezeMode == 2 ? OVERSHOOT_CAP[strengthLevel] : 0.9;
            double best = 0; // at rest is always a stop
            double prevW = -cap, prevPos = warpTime(mid, s0, s1, -cap);
            int steps = 1000;
            for (int n = 1; n <= steps; n++) {
                double w = -cap + 2 * cap * n / steps;
                double pos = warpTime(mid, s0, s1, w); // NaN when clipped away
                if (!Double.isNaN(pos) && !Double.isNaN(prevPos) && Math.abs(pos - prevPos) < (s1 - s0) / 2) {
                    double line = grid.E3(pos);
                    if (pos != prevPos && (prevPos - line) * (pos - line) <= 0) {
                        double at = prevW + (w - prevW) * (line - prevPos) / (pos - prevPos);
                        if (Math.abs(at - raw) < Math.abs(best - raw)) {
                            best = at;
                        }
                    }
                }
                prevW = w;
                prevPos = pos;
            }
            return best;
        } catch (Throwable t) {
            MOD.log("snap failed: " + t);
            return raw;
        }
    }

    static void handleMove(double x, double y) {
        if (!dragging) {
            myn found = null;
            int line = -1;
            for (myn lane : liveLanes()) {
                double[] g = handleGeometry(lane);
                if (g == null) {
                    continue;
                }
                double[] o = localOrigin(lane);
                double lx = x - o[0], ly = y - o[1];
                int h = hitLine(g, lx, ly);
                if (h < 0 && hitWarp(g, lx, ly)) {
                    h = 4;
                }
                if (h >= 0) {
                    found = lane;
                    line = h;
                    break;
                }
            }
            if (found != hoverLane || line != hoverLine) {
                myn old = hoverLane;
                hoverLane = found;
                hoverLine = line;
                if (old != null) {
                    old.qlO();
                }
                if (found != null) {
                    found.qlO();
                }
            }
            return;
        }
        if (dragLane == null) {
            return;
        }
        double[] g = handleGeometry(dragLane);
        if (g == null) {
            return;
        }
        double[] o = localOrigin(dragLane);
        if (rampDrag) {
            dragK = (dragStartY - (y - o[1])) / g[4];
        } else if (warpMode) {
            double half = (g[11] - g[8]) / 2 + g[1];
            dragK = snapWarp(dragLane, g, warpAmount(g[0], half, x - o[0]));
        } else {
            double ly = y - o[1];
            double centre = g[4] / 2;
            double denom = dragStartY - centre;
            if (Math.abs(denom) < 1) {
                denom = denom >= 0 ? 1 : -1;
            }
            dragK = (ly - centre) / denom;
        }
        if (!warpMode) {
            dragK = limitDrag(dragLane, g, dragK, rampDrag);
        }
        dragLane.qlO();
    }

    @Hook(id = "guides", target = wUk.class, method = "MRY(Lcom/bitwig/graphics/SYo;)V",
            at = At.BEFORE_RETURN, allReturns = true)
    public static void paint(@This wUk timeline, @Arg(0) SYo canvas) {
        if (!(timeline instanceof myn lane)) {
            return;
        }
        LANES.add(lane);
        LANE_FRAME.put(lane, paintFrame);
        drawHeightHandles(lane, canvas);
    }

    // The cursor-column button: a separator and a circular Log Warp button, drawn over the window.
    @Hook(id = "window-button", target = duG.class, method = "MRY(Lcom/bitwig/graphics/SYo;)V",
            at = At.BEFORE_RETURN, allReturns = true)
    public static void windowButton(@This duG window, @Arg(0) SYo canvas) {
        paintFrame++;
        tfK size = window.FCz().Ssz();
        double w = size.FzB();
        windowW = w;
        lastWindow = window;
        double cx = w - CENTRE_FROM_RIGHT;
        double cy = BTN_Y + BTN_SIZE / 2;
        iok white = new iok(1f, 1f, 1f, 1f);
        // Each colour is a pair: the bright edge (also used for solid pieces) and the darker shade inside.
        iok[] grey = {new iok(0.71f, 0.71f, 0.71f, 1f), new iok(0.36f, 0.36f, 0.36f, 1f)};
        iok[] greyHover = {white, new iok(0.45f, 0.45f, 0.45f, 1f)};
        iok[] orange = {new iok(1.00f, 0.61f, 0.24f, 1f), new iok(0.54f, 0.29f, 0.11f, 1f)};
        iok[] green = {new iok(0.35f, 0.90f, 0.40f, 1f), new iok(0.15f, 0.38f, 0.18f, 1f)};
        iok[] blue = {new iok(0.36f, 0.65f, 1.00f, 1f), new iok(0.14f, 0.28f, 0.47f, 1f)};
        iok[][] strength = {green, blue, orange};
        iok[][] path = {orange, green, blue};
        canvas.qoU();
        canvas.cfM(cx - 15, 560, 30, 2, white);
        drawWarpIcon(canvas, cx, cy, logWarpOn ? orange : (hoverCell == 0 ? greyHover : grey));
        drawStrengthIcon(canvas, cx, cy + 56, strength[strengthLevel]);
        drawPathIcon(canvas, cx, cy + 112, path[squeezeMode]);
        drawClipIcon(canvas, cx, cy + 168, clipOn ? orange : (hoverCell == 3 ? greyHover : grey));
        drawMirrorIcon(canvas, cx, cy + 224, mirrorOn ? orange : (hoverCell == 4 ? greyHover : grey));
        if (hoverCell >= 0 && System.currentTimeMillis() - hoverSince >= 2000) {
            String[] names = {"Warp", "Strength", "Path", "Clip", "Mirror"};
            String name = names[hoverCell];
            double labelW = canvas.cfM(name).Hnt();
            canvas.cfM(cx - 36 - labelW, cy + 56.0 * hoverCell + 4, name, white);
        }
        canvas.ucQ();
    }

    // The column icons are drawn in a 24-unit box, shown ICON units wide and centred on the button.
    private static final double ICON = 32;

    // One closed shape from x,y pairs: filled, then outlined. turn rotates it anticlockwise, in degrees.
    private static void shape(SYo canvas, double cx, double cy, double turn, iok fill, iok edge, double line, double... pts) {
        double[] p = place(cx, cy, turn, pts);
        for (int pass = 0; pass < 2; pass++) {
            canvas.nVd();
            canvas.MRY(p[0], p[1]);
            for (int i = 2; i < p.length; i += 2) {
                canvas.cfM(p[i], p[i + 1]);
            }
            canvas.cfM(p[0], p[1]);
            if (pass == 0) {
                canvas.Hnt(fill);
                canvas.wGc();
            } else {
                canvas.MRY(edge);
                canvas.IwV(line * ICON / 24);
                canvas.hbP();
            }
        }
    }

    // Box coordinates to screen coordinates.
    private static double[] place(double cx, double cy, double turn, double[] pts) {
        double k = ICON / 24;
        double cos = Math.cos(Math.toRadians(turn));
        double sin = Math.sin(Math.toRadians(turn));
        double[] out = new double[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            double dx = (pts[i] - 12) * k;
            double dy = (pts[i + 1] - 12) * k;
            out[i] = cx + dx * cos + dy * sin;
            out[i + 1] = cy - dx * sin + dy * cos;
        }
        return out;
    }

    // Warp: the solid top point, split from the two shaded lower pieces.
    private static void drawWarpIcon(SYo canvas, double cx, double cy, iok[] c) {
        shape(canvas, cx, cy, 0, c[0], c[0], 1.3, 8, 3, 10.74, 12.3, 8.97, 12.3, 8.3, 10, 7.71, 12.3, 5.59, 12.3);
        shape(canvas, cx, cy, 0, c[1], c[0], 1.3, 2, 13, 5, 14.6, 7.12, 14.6, 6, 19, 1, 15.4);
        shape(canvas, cx, cy, 0, c[1], c[0], 1.3, 9.64, 14.6, 11.41, 14.6, 13, 20, 22, 20, 22, 22, 11.8, 22);
    }

    // Strength: a dumbbell with a shaded handle and solid weights.
    private static void drawStrengthIcon(SYo canvas, double cx, double cy, iok[] c) {
        shape(canvas, cx, cy, 45, c[1], c[0], 1.3, 8.8, 10, 15.2, 10, 15.2, 14, 8.8, 14);
        double[][] plates = {{6.1, 4.5}, {15.5, 4.5}, {1.5, 7}, {20.1, 7}};
        for (double[] w : plates) {
            double x = w[0];
            double y = w[1];
            shape(canvas, cx, cy, 45, c[0], c[0], 1.0, x, y, x + 2.4, y, x + 2.4, 24 - y, x, 24 - y);
        }
    }

    // Path: four separate solid arrows.
    private static void drawPathIcon(SYo canvas, double cx, double cy, iok[] c) {
        for (int quarter = 0; quarter < 4; quarter++) {
            shape(canvas, cx, cy, 90 * quarter, c[0], c[0], 1.3, 12, 0.8, 16, 5.6, 13.6, 5.6, 13.6, 9, 10.4, 9, 10.4, 5.6, 8, 5.6);
        }
    }

    // Clip: solid scissors, turned 45 degrees anticlockwise. Coordinates are upright, about the box centre.
    private static void drawClipIcon(SYo canvas, double cx, double cy, iok[] c) {
        shape(canvas, cx, cy, 45, c[0], c[0], 1.3,
                19, 1, 19.6, 2.2, 19.85, 3.65, 19.7, 4.9, 19.2, 6, 13.7, 14, 11.6, 12.4);
        shape(canvas, cx, cy, 45, c[0], c[0], 1.3,
                5, 1, 4.4, 2.2, 4.15, 3.65, 4.3, 4.9, 4.8, 6, 10.3, 14, 12.4, 12.4);
        double[] shanks = place(cx, cy, 45, new double[] {12.2, 13, 15.4, 16.4, 11.8, 13, 8.6, 16.4});
        for (int i = 0; i < 8; i += 4) {
            canvas.nVd();
            canvas.MRY(shanks[i], shanks[i + 1]);
            canvas.cfM(shanks[i + 2], shanks[i + 3]);
            canvas.MRY(c[0]);
            canvas.IwV(2.4 * ICON / 24);
            canvas.hbP();
        }
        double[] rings = place(cx, cy, 45, new double[] {6.6, 18.8, 17.4, 18.8});
        for (int i = 0; i < 4; i += 2) {
            canvas.nVd();
            canvas.MRY(rings[i], rings[i + 1], 3 * ICON / 24);
            canvas.MRY(c[0]);
            canvas.IwV(2.2 * ICON / 24);
            canvas.hbP();
        }
    }

    // Mirror: a solid base and one shaded arrow bouncing off it.
    private static void drawMirrorIcon(SYo canvas, double cx, double cy, iok[] c) {
        shape(canvas, cx, cy, 0, c[0], c[0], 1.3, 1.5, 20.8, 22.5, 20.8, 22.5, 23.3, 1.5, 23.3);
        shape(canvas, cx, cy, 0, c[1], c[0], 1.3, 2, 6.1, 5.2, 4.3, 11, 13.5, 14.9, 7.3, 12.4, 5.8,
                21.6, 1.5, 21, 11.7, 18.3, 9.8, 12.8, 18.5, 9.4, 18.5);
    }

    // Asks the window to repaint, so the button redraws in its new state (colour or hover outline).
    // Window-level repaints don't reach the cursor column, so the window is asked directly.
    static void redrawWindow() {
        if (lastWindow != null) {
            lastWindow.sTD();
        }
    }

    // The button's hit area: a cell across the column's width, so clicks register almost to the edges, like the cursor tools.
    static boolean onCell(double x, double y, int i) {
        if (windowW <= 0) {
            return false;
        }
        double cx = windowW - CENTRE_FROM_RIGHT;
        double cy = BTN_Y + BTN_SIZE / 2 + 56.0 * i;
        return Math.abs(x - cx) <= 30 && Math.abs(y - cy) <= 28;
    }

    // The strength button's hit area: the cell below the Log button.
    static boolean onStrength(double x, double y) {
        if (windowW <= 0) {
            return false;
        }
        double cx = windowW - CENTRE_FROM_RIGHT;
        double cy = BTN_Y + BTN_SIZE / 2 + 56;
        return Math.abs(x - cx) <= 30 && Math.abs(y - cy) <= 28;
    }

    // One repaint about two seconds after the pointer enters a cell, so the label shows without more movement.
    static void scheduleLabelRedraw() {
        final long entered = hoverSince;
        new Thread(() -> {
            try {
                Thread.sleep(2050);
            } catch (InterruptedException e) {
                return;
            }
            if (hoverSince == entered && hoverCell >= 0 && lastWindow != null) {
                lastWindow.sTD();
            }
        }).start();
    }

    // Which of the five column cells the pointer is over, or -1.
    static int cellAt(double x, double y) {
        if (windowW <= 0) {
            return -1;
        }
        for (int i = 0; i < 5; i++) {
            double cx = windowW - CENTRE_FROM_RIGHT;
            double cy = BTN_Y + BTN_SIZE / 2 + 56.0 * i;
            if (Math.abs(x - cx) <= 30 && Math.abs(y - cy) <= 28) {
                return i;
            }
        }
        return -1;
    }

    private static boolean onButton(double x, double y) {
        if (windowW <= 0) {
            return false;
        }
        double cx = windowW - CENTRE_FROM_RIGHT;
        double cy = BTN_Y + BTN_SIZE / 2;
        return Math.abs(x - cx) <= 30 && Math.abs(y - cy) <= 28;
    }

    // The mouse moving: the button shows its white outline while the pointer is over it.
    @Hook(id = "log-warp-hover", target = dpl.class, method = "cfM(Leox;)V", at = At.ENTRY)
    public static void hover(@This dpl dispatcher, @Arg(0) eox event) {
        if (!(event instanceof epf move)) {
            return;
        }
        if (dragging) {
            if (dispatcher.E3 != null) {
                dispatcher.E3 = null; // cancel Bitwig's own drag, so it can't move lanes
            }
        }
        moveMods = move.TMF();
        handleMove(move.wGc(), move.eLY());
        boolean now = onButton(move.wGc(), move.eLY());
        if (now != hovered) {
            hovered = now;
            redrawWindow();
        }
        int cell = cellAt(move.wGc(), move.eLY());
        if (cell != hoverCell) {
            if (hoverCell < 0 && cell >= 0) {
                hoverSince = System.currentTimeMillis();
                scheduleLabelRedraw();
            }
            hoverCell = cell;
            redrawWindow();
        }
    }

    // Ends a height drag. Nothing is written yet; that is part three.
    static void endDrag(String why) {
        if (dragging) {
            dragging = false;
            double k = dragK;
            boolean warp = warpMode;
            boolean ramp = rampDrag;
            rampDrag = false;
            warpMode = false;
            if (dragLane != null) {
                if (ramp) {
                    if (Math.abs(k) > 0.001) {
                        commitRamp(dragLane, k, rampSide);
                    }
                } else if (warp && Math.abs(k) > 0.001) {
                    commitWarp(dragLane, k);
                } else if (!warp && Math.abs(k - 1) > 0.001) {
                    commitHeight(dragLane, k);
                }
                dragLane.qlO();
            }
        }
    }

    // Writes the scaled values as one undo step named "Height", after the current event.
    // Values are set in place, so each point keeps its time and curve.
    static void commitHeight(myn lane, double k) {
        if (!(lane.kIh() instanceof yiy own)) {
            return;
        }
        double[] g = handleGeometry(lane);
        if (g == null) {
            return;
        }
        double s0 = g[6], s1 = g[7];
        CHR.Grk().runAtEndOfCurrentEvent(() -> {
            IOJ change = null;
            try {
                if (!(own.MYI().cc_() instanceof oDc document)) {
                    MOD.log("height commit: document not found");
                    return;
                }
                change = new IOJ();
                if (!change.cfM(document, "Height")) {
                    change = null;
                    MOD.log("height commit: undo step not started");
                    return;
                }
                GVR auto = own.LaE();
                PQT pts = auto == null ? null : auto.tSS();
                if (pts == null) {
                    MOD.log("height commit: no point curve");
                    return;
                }
                int n = 0;
                double[] sp = span(pts, s0, s1);
                for (Object o : pts.cfM()) {
                    if (o instanceof hMP p && o instanceof dfo d && p.x3t() >= s0 && p.x3t() <= s1) {
                        double v = stretched(level(pts, d), k, sp);
                        d.cfM(stored(pts, v), pts.bS_());
                        n++;
                    }
                }
            } catch (Throwable t) {
                MOD.log("height commit failed: " + t);
            } finally {
                if (change != null) {
                    try {
                        change.MRY();
                    } catch (Throwable t) {
                        MOD.log("undo step finish failed: " + t);
                    }
                }
            }
        });
    }

    @Hook(id = "height-release", target = dpl.class, method = "cfM(Leox;)V", at = At.ENTRY)
    public static void heightRelease(@This dpl dispatcher, @Arg(0) eox event) {
        if (event instanceof eoZ) {
            endDrag("release");
        }
    }

    @Hook(id = "height-release-direct", target = dpl.class, method = "cfM(LeoZ;)V", at = At.ENTRY)
    public static void heightReleaseDirect(@This dpl dispatcher, @Arg(0) eoZ event) {
        endDrag("release, direct");
    }

    // A press, seen as the window starts handling it: one on the button toggles Log Warp.
    @Hook(id = "log-warp-press", target = dpl.class, method = "cfM(Leox;)V", at = At.ENTRY)
    public static void press(@This dpl dispatcher, @Arg(0) eox event) {
        if (!(event instanceof eoY press)) {
            return;
        }
        handlePress(press.wGc(), press.eLY());
        if (onCell(press.wGc(), press.eLY(), 2)) {
            squeezeMode = (squeezeMode + 1) % 3;
            redrawWindow();
            return;
        }
        if (onCell(press.wGc(), press.eLY(), 3)) {
            clipOn = !clipOn;
            redrawWindow();
            return;
        }
        if (onCell(press.wGc(), press.eLY(), 4)) {
            mirrorOn = !mirrorOn;
            redrawWindow();
            return;
        }
        if (onStrength(press.wGc(), press.eLY())) {
            strengthLevel = (strengthLevel + 1) % 3;
            redrawWindow();
            return;
        }
        if (onButton(press.wGc(), press.eLY())) {
            toggleLogWarp();
            redrawWindow();
        }
    }
}
