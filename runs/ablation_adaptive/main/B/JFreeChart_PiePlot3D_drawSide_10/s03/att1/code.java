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

    g2.setStroke(outlineStroke);

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    if (extent < 0.0) {
        drawClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, drawFront, drawBack);
    } else if (extent > 0.0) {
        drawAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, drawFront, drawBack);
    }
}

private void drawClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, boolean drawFront, boolean drawBack) {
    // implementation of the clockwise drawing logic
}

private void drawAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, boolean drawFront, boolean drawBack) {
    // implementation of the anti-clockwise drawing logic
}

private void drawArea(Graphics2D g2, Area area, Paint paint, Paint outlinePaint, boolean draw) {
    if (draw) {
        g2.setPaint(paint);
        g2.fill(area);
        g2.setPaint(outlinePaint);
        g2.draw(area);
    }
}