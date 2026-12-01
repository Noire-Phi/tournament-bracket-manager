package ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * The login panel's illustration: an 8-player bracket in dark ink on amber, one player's path filled in
 * all the way to the trophy. Drawn on a fixed 400 x 300 grid and scaled to fit, so it stays sharp at any size.
 * When it first appears the rounds draw in from left to right (skipped with reduced motion).
 */
final class BracketArt extends JPanel {
    private static final double GRID_W = 400, GRID_H = 300;
    private static final double MAX_SCALE = 1.5;
    private static final double SLOT_H = 22, SLOT_GAP = 6, MATCH_STEP = 75, TOP = 12;
    private static final double R1_X = 0, R1_W = 96, R2_X = 128, R2_W = 88, R3_X = 248, R3_W = 80;
    private static final double TROPHY_X = 380, TROPHY_R = 20;
    private static final double LINE = 1.5, PATH_LINE = 3;
    private static final int DRAW_IN_MS = Theme.MOTION_SLOW_MS * 3;

    private final Color ink = Theme.ON_PRIMARY;
    private double progress = 0;
    private boolean started;

    BracketArt() {
        setOpaque(false);
        setFocusable(false);
        getAccessibleContext().setAccessibleName("Illustration of a tournament bracket");
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension((int) GRID_W, (int) GRID_H);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension((int) (GRID_W / 2), (int) (GRID_H / 2));
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (started) return;
        started = true;
        Motion.after(Theme.MOTION_MS, () -> Motion.animate(DRAW_IN_MS, t -> {
            progress = t;
            repaint();
        }, null));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        java.awt.Insets in = getInsets();
        double w = getWidth() - in.left - in.right, h = getHeight() - in.top - in.bottom;
        double scale = Math.min(MAX_SCALE, Math.min(w / GRID_W, h / GRID_H));
        g2.translate(in.left + (w - GRID_W * scale) / 2, in.top + (h - GRID_H * scale) / 2);
        g2.scale(scale, scale);

        // Each step fades in over its own slice of the draw-in: round 1, its links, round 2, ... the trophy.
        for (int m = 0; m < 4; m++) {
            double top = TOP + m * MATCH_STEP;
            float a = stage(0.00 + m * 0.06, 0.30 + m * 0.06);
            slot(g2, R1_X, top, R1_W, m == 0 ? Fill.WON : Fill.NONE, a);
            slot(g2, R1_X, top + SLOT_H + SLOT_GAP, R1_W, (m == 1) ? Fill.WON : Fill.NONE, a);
            link(g2, R1_X + R1_W, top + SLOT_H / 2, top + SLOT_H + SLOT_GAP + SLOT_H / 2, R2_X,
                    m == 0 ? 1 : 0, stage(0.30, 0.48));
        }
        for (int i = 0; i < 4; i++) {
            double cy = TOP + i * MATCH_STEP + SLOT_H + SLOT_GAP / 2;
            slot(g2, R2_X, cy - SLOT_H / 2, R2_W, i == 0 ? Fill.WON : (i == 1 ? Fill.ADVANCED : Fill.NONE),
                    stage(0.42, 0.60));
        }
        double[] r2Centers = new double[4];
        for (int i = 0; i < 4; i++) r2Centers[i] = TOP + i * MATCH_STEP + SLOT_H + SLOT_GAP / 2;
        link(g2, R2_X + R2_W, r2Centers[0], r2Centers[1], R3_X, 1, stage(0.58, 0.72));
        link(g2, R2_X + R2_W, r2Centers[2], r2Centers[3], R3_X, 0, stage(0.58, 0.72));
        double f0 = (r2Centers[0] + r2Centers[1]) / 2, f1 = (r2Centers[2] + r2Centers[3]) / 2;
        float a3 = stage(0.68, 0.82);
        slot(g2, R3_X, f0 - SLOT_H / 2, R3_W, Fill.WON, a3);
        slot(g2, R3_X, f1 - SLOT_H / 2, R3_W, Fill.NONE, a3);
        link(g2, R3_X + R3_W, f0, f1, TROPHY_X - TROPHY_R, 1, stage(0.80, 0.90));
        trophy(g2, (f0 + f1) / 2, stage(0.86, 1.0));
        g2.dispose();
    }

    private enum Fill { NONE, ADVANCED, WON }

    /** One player slot: an outline with a faint name bar, or a dark fill with an amber name bar. */
    private void slot(Graphics2D g, double x, double y, double w, Fill fill, float alpha) {
        if (alpha <= 0) return;
        Graphics2D g2 = faded(g, alpha);
        RoundRectangle2D box = new RoundRectangle2D.Double(x, y, w, SLOT_H, 8, 8);
        double barW = w * (fill == Fill.NONE ? 0.42 : 0.55);
        RoundRectangle2D bar = new RoundRectangle2D.Double(x + 8, y + SLOT_H / 2 - 2.5, barW, 5, 5, 5);
        if (fill == Fill.NONE) {
            g2.setColor(ink);
            g2.setStroke(new BasicStroke((float) LINE));
            g2.draw(box);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * 0.3f));
            g2.fill(bar);
        } else {
            g2.setColor(ink);
            g2.fill(box);
            g2.setColor(fill == Fill.WON ? Theme.PRIMARY : Theme.INK_MUTED);
            g2.fill(bar);
        }
        g2.dispose();
    }

    /**
     * The bracket line joining two slots and carrying the winner on: out from each slot, down to the middle,
     * then across to the next round. winner 1 = the top slot's line is drawn heavier (the path to the trophy).
     */
    private void link(Graphics2D g, double fromX, double yTop, double yBottom, double toX, int winner, float alpha) {
        if (alpha <= 0) return;
        Graphics2D g2 = faded(g, alpha);
        double mid = fromX + (toX - fromX) / 2, cy = (yTop + yBottom) / 2;
        g2.setColor(ink);
        g2.setStroke(new BasicStroke((float) LINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D all = new Path2D.Double();
        all.moveTo(fromX, yTop);
        all.lineTo(mid, yTop);
        all.lineTo(mid, yBottom);
        all.lineTo(fromX, yBottom);
        all.moveTo(mid, cy);
        all.lineTo(toX, cy);
        g2.draw(all);
        if (winner == 1) {
            g2.setStroke(new BasicStroke((float) PATH_LINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D path = new Path2D.Double();
            path.moveTo(fromX, yTop);
            path.lineTo(mid, yTop);
            path.lineTo(mid, cy);
            path.lineTo(toX, cy);
            g2.draw(path);
        }
        g2.dispose();
    }

    /** The champion: a dark disc with the amber trophy glyph, growing in slightly as it fades in. */
    private void trophy(Graphics2D g, double cy, float alpha) {
        if (alpha <= 0) return;
        Graphics2D g2 = faded(g, alpha);
        double r = TROPHY_R * (0.85 + 0.15 * alpha);
        g2.setColor(ink);
        g2.fill(new java.awt.geom.Ellipse2D.Double(TROPHY_X - r, cy - r, 2 * r, 2 * r));
        int glyph = (int) Math.round(r * 1.2);
        Glyphs.paint(g2, Glyphs.Kind.TROPHY, (int) Math.round(TROPHY_X - glyph / 2.0),
                (int) Math.round(cy - glyph / 2.0), glyph, Theme.PRIMARY);
        g2.dispose();
    }

    private Graphics2D faded(Graphics2D g, float alpha) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        return g2;
    }

    /** How far one step is through its fade, 0..1, given the overall draw-in progress. */
    private float stage(double start, double end) {
        return (float) Math.max(0, Math.min(1, (progress - start) / (end - start)));
    }
}
