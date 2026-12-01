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

    boolean isClockwise = extent < 0.0;
    boolean startsAtFront = isAngleAtFront(start);
    boolean endsAtBack = isAngleAtBack(end);

    Area side1 = createSideArea(arc, plotArea, startsAtFront, isClockwise);
    Area side2 = createSideArea(arc, plotArea, !startsAtFront, !isClockwise);

    if (isClockwise) {
        side1.intersect(startsAtFront ? front : back);
        side2.intersect(endsAtBack ? back : front);
    } else {
        side1.intersect(startsAtFront ? front : back);
        side2.intersect(endsAtBack ? back : front);
    }

    g2.setPaint(paint);
    if (drawFront) {
        g2.fill(front);
    }
    if (drawBack) {
        g2.fill(back);
    }

    g2.setPaint(outlinePaint);
    if (drawFront) {
        g2.draw(front);
    }
    if (drawBack) {
        g2.draw(back);
    }
}

private Area createSideArea(Arc2D arc, Rectangle2D plotArea, boolean startsAtFront, boolean isClockwise) {
    double x1 = startsAtFront ? arc.getStartPoint().getX() : arc.getEndPoint().getX();
    double x2 = startsAtFront ? arc.getEndPoint().getX() : arc.getStartPoint().getX();
    if (isClockwise) {
        x1 = Math.min(x1, plotArea.getX());
        x2 = Math.max(x2, plotArea.getMaxX());
    }
    return new Area(new Rectangle2D.Double(x1, plotArea.getY(), x2 - x1, plotArea.getHeight()));
}