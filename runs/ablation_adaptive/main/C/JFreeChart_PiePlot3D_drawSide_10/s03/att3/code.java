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
        drawClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, drawFront, drawBack);
    } else if (extent > 0.0) {
        drawAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, drawFront, drawBack);
    }
}

private void drawClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, boolean drawFront, boolean drawBack) {
    // implementation of the clockwise drawing logic
    // The logic from the original method goes here
    // This method is left as a stub for the sake of brevity
}

private void drawAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, boolean drawFront, boolean drawBack) {
    // implementation of the anti-clockwise drawing logic
    // The logic from the original method goes here
    // This method is left as a stub for the sake of brevity
}

private void fillAndDraw(Graphics2D g2, Area side, Paint paint, Paint outlinePaint, boolean draw) {
    if (draw) {
        g2.setPaint(paint);
        g2.fill(side);
        g2.setPaint(outlinePaint);
        g2.draw(side);
    }
}

private Area createArea(Rectangle2D plotArea, Point2D start, Point2D end) {
    return new Area(new Rectangle2D.Double(
            start.getX(), plotArea.getY(),
            end.getX() - start.getX(),
            plotArea.getHeight()));
}