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

    Area side1, side2;
    boolean isStartAtFront = isAngleAtFront(start);
    boolean isEndAtBack = isAngleAtBack(end);

    if (extent < 0.0) {
        drawClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, extent, end, isStartAtFront, isEndAtBack);
    } else if (extent > 0.0) {
        drawAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, extent, end, isStartAtFront, isEndAtBack);
    }
}

private void drawClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double extent, double end, boolean isStartAtFront, boolean isEndAtBack) {
    // implementation of the clockwise drawing logic
}

private void drawAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double extent, double end, boolean isStartAtFront, boolean isEndAtBack) {
    // implementation of the anticlockwise drawing logic
}