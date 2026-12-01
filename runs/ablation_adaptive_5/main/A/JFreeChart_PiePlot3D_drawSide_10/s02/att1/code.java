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

    g2.setStroke(outlineStroke);

    if (extent < 0.0) {
        drawClockwiseSide(g2, plotArea, arc, front, back,
                sidePaint, outlinePaint, drawFront, drawBack);
    } else if (extent > 0.0) {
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
    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(start)) {
        if (isAngleAtBack(end)) {
            drawTransition(
                    g2,
                    createSide(plotArea, plotArea.getX(), endX, back),
                    drawBack,
                    createSide(plotArea, plotArea.getX(), startX, front),
                    drawFront,
                    paint,
                    outlinePaint);
        } else if (arc.getAngleExtent() > -180.0) {
            drawArea(g2, createSide(plotArea, endX, startX, front),
                    drawFront, paint, outlinePaint);
        } else {
            drawWrappedSide(
                    g2,
                    createSide(plotArea, plotArea.getX(), startX, front),
                    createSide(plotArea, endX, plotArea.getMaxX(), front),
                    drawFront,
                    back,
                    drawBack,
                    paint,
                    outlinePaint);
        }
        return;
    }

    if (isAngleAtFront(end)) {
        drawTransition(
                g2,
                createSide(plotArea, startX, plotArea.getMaxX(), back),
                drawBack,
                createSide(plotArea, endX, plotArea.getMaxX(), front),
                drawFront,
                paint,
                outlinePaint);
    } else if (arc.getAngleExtent() > -180.0) {
        drawArea(g2, createSide(plotArea, startX, endX, back),
                drawBack, paint, outlinePaint);
    } else {
        drawWrappedSide(
                g2,
                createSide(plotArea, startX, plotArea.getMaxX(), back),
                createSide(plotArea, plotArea.getX(), endX, back),
                drawBack,
                front,
                drawFront,
                paint,
                outlinePaint);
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
    double end = start + arc.getAngleExtent();
    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(start)) {
        if (isAngleAtBack(end)) {
            drawTransition(
                    g2,
                    createSide(plotArea, endX, plotArea.getMaxX(), back),
                    drawBack,
                    createSide(plotArea, startX, plotArea.getMaxX(), front),
                    drawFront,
                    paint,
                    outlinePaint);
        } else if (arc.getAngleExtent() < 180.0) {
            drawArea(g2, createSide(plotArea, startX, endX, front),
                    drawFront, paint, outlinePaint);
        } else {
            drawWrappedSide(
                    g2,
                    createSide(plotArea, startX, plotArea.getMaxX(), front),
                    createSide(plotArea, plotArea.getX(), endX, front),
                    drawFront,
                    back,
                    drawBack,
                    paint,
                    outlinePaint);
        }
        return;
    }

    if (isAngleAtFront(end)) {
        drawTransition(
                g2,
                createSide(plotArea, plotArea.getX(), startX, back),
                drawBack,
                createSide(plotArea, plotArea.getX(), endX, front),
                drawFront,
                paint,
                outlinePaint);
    } else if (arc.getAngleExtent() < 180.0) {
        drawArea(g2, createSide(plotArea, endX, startX, back),
                drawBack, paint, outlinePaint);
    } else {
        drawWrappedSide(
                g2,
                createSide(plotArea, startX, plotArea.getX(), back),
                createSide(plotArea, endX, plotArea.getMaxX(), back),
                drawBack,
                front,
                drawFront,
                paint,
                outlinePaint);
    }
}

private Area createSide(Rectangle2D plotArea,
                        double startX,
                        double endX,
                        Area clippingArea) {

    Area side = new Area(new Rectangle2D.Double(
            startX,
            plotArea.getY(),
            endX - startX,
            plotArea.getHeight()));
    side.intersect(clippingArea);
    return side;
}

private void drawTransition(Graphics2D g2,
                            Area first,
                            boolean drawFirst,
                            Area second,
                            boolean drawSecond,
                            Paint paint,
                            Paint outlinePaint) {

    drawArea(g2, first, drawFirst, paint, outlinePaint);
    drawArea(g2, second, drawSecond, paint, outlinePaint);
}

private void drawArea(Graphics2D g2,
                      Area area,
                      boolean enabled,
                      Paint paint,
                      Paint outlinePaint) {

    if (!enabled) {
        return;
    }

    g2.setPaint(paint);
    g2.fill(area);
    g2.setPaint(outlinePaint);
    g2.draw(area);
}

private void drawWrappedSide(Graphics2D g2,
                             Area firstSide,
                             Area secondSide,
                             boolean drawSides,
                             Area oppositeSide,
                             boolean drawOppositeSide,
                             Paint paint,
                             Paint outlinePaint) {

    g2.setPaint(paint);

    if (drawSides) {
        g2.fill(firstSide);
        g2.fill(secondSide);
    }
    if (drawOppositeSide) {
        g2.fill(oppositeSide);
    }

    g2.setPaint(outlinePaint);

    if (drawSides) {
        g2.draw(firstSide);
        g2.draw(secondSide);
    }
    if (drawOppositeSide) {
        g2.draw(oppositeSide);
    }
}