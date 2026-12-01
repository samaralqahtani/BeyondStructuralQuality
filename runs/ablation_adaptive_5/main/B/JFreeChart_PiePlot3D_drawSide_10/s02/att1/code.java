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

    paint = getSidePaint(paint);
    g2.setStroke(outlineStroke);

    double extent = arc.getAngleExtent();
    if (extent < 0.0) {
        drawClockwiseSide(g2, plotArea, arc, front, back, paint,
                outlinePaint, drawFront, drawBack);
    }
    else if (extent > 0.0) {
        drawAnticlockwiseSide(g2, plotArea, arc, front, back, paint,
                outlinePaint, drawFront, drawBack);
    }
}

private Paint getSidePaint(Paint paint) {
    if (getDarkerSides() && paint instanceof Color) {
        return ((Color) paint).darker();
    }
    return paint;
}

private void drawClockwiseSide(Graphics2D g2,
                               Rectangle2D plotArea,
                               Arc2D arc,
                               Area front,
                               Area back,
                               Paint paint,
                               Paint outlinePaint,
                               boolean drawFront,
                               boolean drawBack) {

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;
    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(start)) {
        if (isAngleAtBack(end)) {
            drawClippedSide(g2, plotArea, back, plotArea.getX(), endX,
                    paint, outlinePaint, drawBack);
            drawClippedSide(g2, plotArea, front, plotArea.getX(), startX,
                    paint, outlinePaint, drawFront);
        }
        else if (extent > -180.0) {
            drawClippedSide(g2, plotArea, front, endX, startX,
                    paint, outlinePaint, drawFront);
        }
        else {
            Area side1 = createClippedSide(
                    plotArea, front, plotArea.getX(), startX);
            Area side2 = createClippedSide(
                    plotArea, front, endX, plotArea.getMaxX());
            drawWrappedSides(g2, side1, side2, front, drawFront,
                    back, drawBack, paint, outlinePaint);
        }
    }
    else {
        if (isAngleAtFront(end)) {
            drawClippedSide(g2, plotArea, back, startX, plotArea.getMaxX(),
                    paint, outlinePaint, drawBack);
            drawClippedSide(g2, plotArea, front, endX, plotArea.getMaxX(),
                    paint, outlinePaint, drawFront);
        }
        else if (extent > -180.0) {
            drawClippedSide(g2, plotArea, back, startX, endX,
                    paint, outlinePaint, drawBack);
        }
        else {
            Area side1 = createClippedSide(
                    plotArea, back, startX, plotArea.getMaxX());
            Area side2 = createClippedSide(
                    plotArea, back, plotArea.getX(), endX);
            drawWrappedSides(g2, side1, side2, back, drawBack,
                    front, drawFront, paint, outlinePaint);
        }
    }
}

private void drawAnticlockwiseSide(Graphics2D g2,
                                   Rectangle2D plotArea,
                                   Arc2D arc,
                                   Area front,
                                   Area back,
                                   Paint paint,
                                   Paint outlinePaint,
                                   boolean drawFront,
                                   boolean drawBack) {

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;
    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(start)) {
        if (isAngleAtBack(end)) {
            drawClippedSide(g2, plotArea, back, endX, plotArea.getMaxX(),
                    paint, outlinePaint, drawBack);
            drawClippedSide(g2, plotArea, front, startX, plotArea.getMaxX(),
                    paint, outlinePaint, drawFront);
        }
        else if (extent < 180.0) {
            drawClippedSide(g2, plotArea, front, startX, endX,
                    paint, outlinePaint, drawFront);
        }
        else {
            Area side1 = createClippedSide(
                    plotArea, front, startX, plotArea.getMaxX());
            Area side2 = createClippedSide(
                    plotArea, front, plotArea.getX(), endX);
            drawWrappedSides(g2, side1, side2, front, drawFront,
                    back, drawBack, paint, outlinePaint);
        }
    }
    else {
        if (isAngleAtFront(end)) {
            drawClippedSide(g2, plotArea, back, plotArea.getX(), startX,
                    paint, outlinePaint, drawBack);
            drawClippedSide(g2, plotArea, front, plotArea.getX(), endX,
                    paint, outlinePaint, drawFront);
        }
        else if (extent < 180.0) {
            drawClippedSide(g2, plotArea, back, endX, startX,
                    paint, outlinePaint, drawBack);
        }
        else {
            Area side1 = createClippedSide(
                    plotArea, back, startX, plotArea.getX());
            Area side2 = createClippedSide(
                    plotArea, back, endX, plotArea.getMaxX());
            drawWrappedSides(g2, side1, side2, back, drawBack,
                    front, drawFront, paint, outlinePaint);
        }
    }
}

private Area createClippedSide(Rectangle2D plotArea,
                               Area clippingArea,
                               double x1,
                               double x2) {

    Area side = new Area(new Rectangle2D.Double(
            x1, plotArea.getY(), x2 - x1, plotArea.getHeight()));
    side.intersect(clippingArea);
    return side;
}

private void drawClippedSide(Graphics2D g2,
                             Rectangle2D plotArea,
                             Area clippingArea,
                             double x1,
                             double x2,
                             Paint paint,
                             Paint outlinePaint,
                             boolean visible) {

    if (visible) {
        Area side = createClippedSide(plotArea, clippingArea, x1, x2);
        drawSideArea(g2, side, paint, outlinePaint);
    }
}

private void drawSideArea(Graphics2D g2,
                          Area side,
                          Paint paint,
                          Paint outlinePaint) {

    g2.setPaint(paint);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.draw(side);
}

private void drawWrappedSides(Graphics2D g2,
                              Area side1,
                              Area side2,
                              Area primaryArea,
                              boolean drawPrimary,
                              Area secondaryArea,
                              boolean drawSecondary,
                              Paint paint,
                              Paint outlinePaint) {

    g2.setPaint(paint);
    if (drawPrimary) {
        g2.fill(side1);
        g2.fill(side2);
    }
    if (drawSecondary) {
        g2.fill(secondaryArea);
    }

    g2.setPaint(outlinePaint);
    if (drawPrimary) {
        g2.draw(side1);
        g2.draw(side2);
    }
    if (drawSecondary) {
        g2.draw(secondaryArea);
    }
}