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
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, drawFront, drawBack);
    } else if (extent > 0.0) {
        handleAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, start, end, drawFront, drawBack);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, boolean drawFront, boolean drawBack) {
    // similar logic as in the original method
}

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, double start, double end, boolean drawFront, boolean drawBack) {
    // similar logic as in the original method
}

private void drawArea(Graphics2D g2, Area area, Paint paint, Paint outlinePaint, boolean draw) {
    if (draw) {
        g2.setPaint(paint);
        g2.fill(area);
        g2.setPaint(outlinePaint);
        g2.draw(area);
    }
}

private Area createArea(Rectangle2D plotArea, Point2D start, Point2D end) {
    return new Area(new Rectangle2D.Double(
            start.getX(), plotArea.getY(),
            end.getX() - start.getX(),
            plotArea.getHeight()));
}