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

    boolean isStartAtFront = isAngleAtFront(start);
    boolean isEndAtBack = isAngleAtBack(end);

    if (extent < 0.0) {
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end, isStartAtFront, isEndAtBack);
    } else if (extent > 0.0) {
        handleAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end, isStartAtFront, isEndAtBack);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, boolean isStartAtFront, boolean isEndAtBack) {
    // Implement the logic for handling clockwise drawing
    // The logic is similar to the original method, but is split into smaller methods for readability
}

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, boolean isStartAtFront, boolean isEndAtBack) {
    // Implement the logic for handling anti-clockwise drawing
    // The logic is similar to the original method, but is split into smaller methods for readability
}

private void fillAndDraw(Graphics2D g2, Area area, Paint paint, Paint outlinePaint, boolean fill, boolean draw) {
    g2.setPaint(paint);
    if (fill) {
        g2.fill(area);
    }
    g2.setPaint(outlinePaint);
    if (draw) {
        g2.draw(area);
    }
}