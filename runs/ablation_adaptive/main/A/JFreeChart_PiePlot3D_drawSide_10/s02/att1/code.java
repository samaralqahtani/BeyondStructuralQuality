protected void drawSide(Graphics2D g2,
                        Rectangle2D plotArea,
                        Arc2D arc,
                        Area front,
                        Area back,
                        Paint paint,
                        Paint outlinePaint,
                        Stroke outlineStroke,
                        boolean drawFront,
                        boolean drawBack) {

    if (getDarkerSides() && paint instanceof Color) {
        paint = ((Color) paint).darker();
    }

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    g2.setStroke(outlineStroke);

    if (extent < 0.0) {
        drawClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, extent, drawFront, drawBack);
    } else if (extent > 0.0) {
        drawAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, extent, drawFront, drawBack);
    }
}

private void drawClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, double extent, boolean drawFront, boolean drawBack) {
    if (isAngleAtFront(start)) {
        drawStartAtFront(g2, plotArea, arc, front, back, paint, outlinePaint, end, extent, drawFront, drawBack);
    } else {
        drawStartAtBack(g2, plotArea, arc, front, back, paint, outlinePaint, end, extent, drawFront, drawBack);
    }
}

private void drawAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, double extent, boolean drawFront, boolean drawBack) {
    if (isAngleAtFront(start)) {
        drawStartAtFront(g2, plotArea, arc, front, back, paint, outlinePaint, end, extent, drawFront, drawBack);
    } else {
        drawStartAtBack(g2, plotArea, arc, front, back, paint, outlinePaint, end, extent, drawFront, drawBack);
    }
}

private void drawStartAtFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double end, double extent, boolean drawFront, boolean drawBack) {
    // implementation
}

private void drawStartAtBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double end, double extent, boolean drawFront, boolean drawBack) {
    // implementation
}