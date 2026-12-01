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

    Paint sidePaint = getSidePaint(paint);
    double extent = arc.getAngleExtent();

    if (extent == 0.0) {
        return;
    }

    g2.setStroke(outlineStroke);

    if (extent < 0.0) {
        drawClockwiseSide(g2, plotArea, arc, front, back,
                sidePaint, outlinePaint, drawFront, drawBack);
    }
    else {
        drawAnticlockwiseSide(g2, plotArea, arc, front, back,
                sidePaint, outlinePaint, drawFront, drawBack);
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
    double end = start + arc.getAngleExtent();
    boolean startsAtFront = isAngleAtFront(start);

    if (startsAtFront) {
        drawClockwiseFromFront(g2, plotArea, arc, front, back,
                paint, outlinePaint, drawFront, drawBack, end);
    }
    else {
        drawClockwiseFromBack(g2, plotArea, arc, front, back,
                paint, outlinePaint, drawFront, drawBack, end);
    }
}

private void drawClockwiseFromFront(Graphics2D g2,
                                    Rectangle2D plotArea,
                                    Arc2D arc,
                                    Area front,
                                    Area back,
                                    Paint paint,
                                    Paint outlinePaint,
                                    boolean drawFront,
                                    boolean drawBack,
                                    double end) {

    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtBack(end)) {
        drawClippedArea(g2, plotArea, back, plotArea.getX(),
                endX - plotArea.getX(), paint, outlinePaint, drawBack);
        drawClippedArea(g2, plotArea, front, plotArea.getX(),
                startX - plotArea.getX(), paint, outlinePaint, drawFront);
        return;
    }

    if (arc.getAngleExtent() > -180.0) {
        drawClippedArea(g2, plotArea, front, endX, startX - endX,
                paint, outlinePaint, drawFront);
        return;
    }

    Area left = createClippedArea(plotArea, front, plotArea.getX(),
            startX - plotArea.getX());
    Area right = createClippedArea(plotArea, front, endX,
            plotArea.getMaxX() - endX);

    drawWrappedAreas(g2, left, right, front, back, paint, outlinePaint,
            drawFront, drawBack);
}

private void drawClockwiseFromBack(Graphics2D g2,
                                   Rectangle2D plotArea,
                                   Arc2D arc,
                                   Area front,
                                   Area back,
                                   Paint paint,
                                   Paint outlinePaint,
                                   boolean drawFront,
                                   boolean drawBack,
                                   double end) {

    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(end)) {
        drawClippedArea(g2, plotArea, back, startX,
                plotArea.getMaxX() - startX,
                paint, outlinePaint, drawBack);
        drawClippedArea(g2, plotArea, front, endX,
                plotArea.getMaxX() - endX,
                paint, outlinePaint, drawFront);
        return;
    }

    if (arc.getAngleExtent() > -180.0) {
        drawClippedArea(g2, plotArea, back, startX, endX - startX,
                paint, outlinePaint, drawBack);
        return;
    }

    Area right = createClippedArea(plotArea, back, startX,
            plotArea.getMaxX() - startX);
    Area left = createClippedArea(plotArea, back, plotArea.getX(),
            endX - plotArea.getX());

    drawWrappedAreas(g2, right, left, back, front, paint, outlinePaint,
            drawBack, drawFront);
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
    double end = start + arc.getAngleExtent();
    boolean startsAtFront = isAngleAtFront(start);

    if (startsAtFront) {
        drawAnticlockwiseFromFront(g2, plotArea, arc, front, back,
                paint, outlinePaint, drawFront, drawBack, end);
    }
    else {
        drawAnticlockwiseFromBack(g2, plotArea, arc, front, back,
                paint, outlinePaint, drawFront, drawBack, end);
    }
}

private void drawAnticlockwiseFromFront(Graphics2D g2,
                                        Rectangle2D plotArea,
                                        Arc2D arc,
                                        Area front,
                                        Area back,
                                        Paint paint,
                                        Paint outlinePaint,
                                        boolean drawFront,
                                        boolean drawBack,
                                        double end) {

    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtBack(end)) {
        drawClippedArea(g2, plotArea, back, endX,
                plotArea.getMaxX() - endX,
                paint, outlinePaint, drawBack);
        drawClippedArea(g2, plotArea, front, startX,
                plotArea.getMaxX() - startX,
                paint, outlinePaint, drawFront);
        return;
    }

    if (arc.getAngleExtent() < 180.0) {
        drawClippedArea(g2, plotArea, front, startX, endX - startX,
                paint, outlinePaint, drawFront);
        return;
    }

    Area right = createClippedArea(plotArea, front, startX,
            plotArea.getMaxX() - startX);
    Area left = createClippedArea(plotArea, front, plotArea.getX(),
            endX - plotArea.getX());

    drawWrappedAreas(g2, right, left, front, back, paint, outlinePaint,
            drawFront, drawBack);
}

private void drawAnticlockwiseFromBack(Graphics2D g2,
                                       Rectangle2D plotArea,
                                       Arc2D arc,
                                       Area front,
                                       Area back,
                                       Paint paint,
                                       Paint outlinePaint,
                                       boolean drawFront,
                                       boolean drawBack,
                                       double end) {

    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(end)) {
        drawClippedArea(g2, plotArea, back, plotArea.getX(),
                startX - plotArea.getX(),
                paint, outlinePaint, drawBack);
        drawClippedArea(g2, plotArea, front, plotArea.getX(),
                endX - plotArea.getX(),
                paint, outlinePaint, drawFront);
        return;
    }

    if (arc.getAngleExtent() < 180.0) {
        drawClippedArea(g2, plotArea, back, endX, startX - endX,
                paint, outlinePaint, drawBack);
        return;
    }

    Area left = createClippedArea(plotArea, back, startX,
            plotArea.getX() - startX);
    Area right = createClippedArea(plotArea, back, endX,
            plotArea.getMaxX() - endX);

    drawWrappedAreas(g2, left, right, back, front, paint, outlinePaint,
            drawBack, drawFront);
}

private Area createClippedArea(Rectangle2D plotArea,
                               Area clippingArea,
                               double x,
                               double width) {

    Area side = new Area(new Rectangle2D.Double(
            x, plotArea.getY(), width, plotArea.getHeight()));
    side.intersect(clippingArea);
    return side;
}

private void drawClippedArea(Graphics2D g2,
                             Rectangle2D plotArea,
                             Area clippingArea,
                             double x,
                             double width,
                             Paint paint,
                             Paint outlinePaint,
                             boolean visible) {

    if (!visible) {
        return;
    }

    Area side = createClippedArea(plotArea, clippingArea, x, width);
    drawArea(g2, side, paint, outlinePaint);
}

private void drawWrappedAreas(Graphics2D g2,
                              Area first,
                              Area second,
                              Area primaryArea,
                              Area secondaryArea,
                              Paint paint,
                              Paint outlinePaint,
                              boolean drawPrimary,
                              boolean drawSecondary) {

    g2.setPaint(paint);

    if (drawPrimary) {
        g2.fill(first);
        g2.fill(second);
    }
    if (drawSecondary) {
        g2.fill(secondaryArea);
    }

    g2.setPaint(outlinePaint);

    if (drawPrimary) {
        g2.draw(first);
        g2.draw(second);
    }
    if (drawSecondary) {
        g2.draw(secondaryArea);
    }
}

private void drawArea(Graphics2D g2,
                      Area area,
                      Paint paint,
                      Paint outlinePaint) {

    g2.setPaint(paint);
    g2.fill(area);
    g2.setPaint(outlinePaint);
    g2.draw(area);
}