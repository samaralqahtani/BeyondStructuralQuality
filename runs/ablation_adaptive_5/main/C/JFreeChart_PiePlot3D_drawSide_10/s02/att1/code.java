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
            drawClockwiseFrontToBack(g2, plotArea, front, back, startX,
                    endX, paint, outlinePaint, drawFront, drawBack);
        }
        else if (extent > -180.0) {
            drawClippedSide(g2, plotArea, endX, startX, front, paint,
                    outlinePaint, drawFront);
        }
        else {
            Area side1 = createClippedSide(plotArea, plotArea.getX(),
                    startX, front);
            Area side2 = createClippedSide(plotArea, endX,
                    plotArea.getMaxX(), front);
            drawAreas(g2, paint, outlinePaint, new Area[] {
                drawFront ? side1 : null,
                drawFront ? side2 : null,
                drawBack ? back : null
            });
        }
    }
    else {
        if (isAngleAtFront(end)) {
            drawClockwiseBackToFront(g2, plotArea, front, back, startX,
                    endX, paint, outlinePaint, drawFront, drawBack);
        }
        else if (extent > -180.0) {
            drawClippedSide(g2, plotArea, startX, endX, back, paint,
                    outlinePaint, drawBack);
        }
        else {
            Area side1 = createClippedSide(plotArea, startX,
                    plotArea.getMaxX(), back);
            Area side2 = createClippedSide(plotArea, plotArea.getX(),
                    endX, back);
            drawAreas(g2, paint, outlinePaint, new Area[] {
                drawBack ? side1 : null,
                drawBack ? side2 : null,
                drawFront ? front : null
            });
        }
    }
}

private void drawClockwiseFrontToBack(Graphics2D g2,
                                      Rectangle2D plotArea,
                                      Area front,
                                      Area back,
                                      double startX,
                                      double endX,
                                      Paint paint,
                                      Paint outlinePaint,
                                      boolean drawFront,
                                      boolean drawBack) {

    Area backSide = createClippedSide(plotArea, plotArea.getX(), endX,
            back);
    Area frontSide = createClippedSide(plotArea, plotArea.getX(), startX,
            front);
    drawAreas(g2, paint, outlinePaint, new Area[] {
        drawBack ? backSide : null,
        drawFront ? frontSide : null
    });
}

private void drawClockwiseBackToFront(Graphics2D g2,
                                      Rectangle2D plotArea,
                                      Area front,
                                      Area back,
                                      double startX,
                                      double endX,
                                      Paint paint,
                                      Paint outlinePaint,
                                      boolean drawFront,
                                      boolean drawBack) {

    Area backSide = createClippedSide(plotArea, startX,
            plotArea.getMaxX(), back);
    Area frontSide = createClippedSide(plotArea, endX,
            plotArea.getMaxX(), front);
    drawAreas(g2, paint, outlinePaint, new Area[] {
        drawBack ? backSide : null,
        drawFront ? frontSide : null
    });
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
            drawAnticlockwiseFrontToBack(g2, plotArea, front, back,
                    startX, endX, paint, outlinePaint, drawFront, drawBack);
        }
        else if (extent < 180.0) {
            drawClippedSide(g2, plotArea, startX, endX, front, paint,
                    outlinePaint, drawFront);
        }
        else {
            Area side1 = createClippedSide(plotArea, startX,
                    plotArea.getMaxX(), front);
            Area side2 = createClippedSide(plotArea, plotArea.getX(),
                    endX, front);
            drawAreas(g2, paint, outlinePaint, new Area[] {
                drawFront ? side1 : null,
                drawFront ? side2 : null,
                drawBack ? back : null
            });
        }
    }
    else {
        if (isAngleAtFront(end)) {
            drawAnticlockwiseBackToFront(g2, plotArea, front, back,
                    startX, endX, paint, outlinePaint, drawFront, drawBack);
        }
        else if (extent < 180.0) {
            drawClippedSide(g2, plotArea, endX, startX, back, paint,
                    outlinePaint, drawBack);
        }
        else {
            Area side1 = createClippedSide(plotArea, startX,
                    plotArea.getX(), back);
            Area side2 = createClippedSide(plotArea, endX,
                    plotArea.getMaxX(), back);
            drawAreas(g2, paint, outlinePaint, new Area[] {
                drawBack ? side1 : null,
                drawBack ? side2 : null,
                drawFront ? front : null
            });
        }
    }
}

private void drawAnticlockwiseFrontToBack(Graphics2D g2,
                                          Rectangle2D plotArea,
                                          Area front,
                                          Area back,
                                          double startX,
                                          double endX,
                                          Paint paint,
                                          Paint outlinePaint,
                                          boolean drawFront,
                                          boolean drawBack) {

    Area backSide = createClippedSide(plotArea, endX,
            plotArea.getMaxX(), back);
    Area frontSide = createClippedSide(plotArea, startX,
            plotArea.getMaxX(), front);
    drawAreas(g2, paint, outlinePaint, new Area[] {
        drawBack ? backSide : null,
        drawFront ? frontSide : null
    });
}

private void drawAnticlockwiseBackToFront(Graphics2D g2,
                                          Rectangle2D plotArea,
                                          Area front,
                                          Area back,
                                          double startX,
                                          double endX,
                                          Paint paint,
                                          Paint outlinePaint,
                                          boolean drawFront,
                                          boolean drawBack) {

    Area backSide = createClippedSide(plotArea, plotArea.getX(), startX,
            back);
    Area frontSide = createClippedSide(plotArea, plotArea.getX(), endX,
            front);
    drawAreas(g2, paint, outlinePaint, new Area[] {
        drawBack ? backSide : null,
        drawFront ? frontSide : null
    });
}

private void drawClippedSide(Graphics2D g2,
                             Rectangle2D plotArea,
                             double x1,
                             double x2,
                             Area clippingArea,
                             Paint paint,
                             Paint outlinePaint,
                             boolean draw) {

    if (draw) {
        Area side = createClippedSide(plotArea, x1, x2, clippingArea);
        drawAreas(g2, paint, outlinePaint, new Area[] {side});
    }
}

private Area createClippedSide(Rectangle2D plotArea,
                               double x1,
                               double x2,
                               Area clippingArea) {

    Area side = new Area(new Rectangle2D.Double(
            x1, plotArea.getY(), x2 - x1, plotArea.getHeight()));
    side.intersect(clippingArea);
    return side;
}

private void drawAreas(Graphics2D g2,
                       Paint paint,
                       Paint outlinePaint,
                       Area[] areas) {

    int i;
    g2.setPaint(paint);
    for (i = 0; i < areas.length; i++) {
        if (areas[i] != null) {
            g2.fill(areas[i]);
        }
    }

    g2.setPaint(outlinePaint);
    for (i = 0; i < areas.length; i++) {
        if (areas[i] != null) {
            g2.draw(areas[i]);
        }
    }
}