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

    Paint sidePaint = paint;
    if (getDarkerSides() && paint instanceof Color) {
        sidePaint = ((Color) paint).darker();
    }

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
            drawArea(g2, createSideArea(plotArea, plotArea.getX(),
                    endX, back), paint, outlinePaint, drawBack);
            drawArea(g2, createSideArea(plotArea, plotArea.getX(),
                    startX, front), paint, outlinePaint, drawFront);
        }
        else if (arc.getAngleExtent() > -180.0) {
            drawArea(g2, createSideArea(plotArea, endX, startX, front),
                    paint, outlinePaint, drawFront);
        }
        else {
            Area[] frontSides = new Area[] {
                createSideArea(plotArea, plotArea.getX(), startX, front),
                createSideArea(plotArea, endX, plotArea.getMaxX(), front)
            };
            drawAreaGroups(g2, frontSides, drawFront,
                    new Area[] {back}, drawBack, paint, outlinePaint);
        }
    }
    else {
        if (isAngleAtFront(end)) {
            drawArea(g2, createSideArea(plotArea, startX,
                    plotArea.getMaxX(), back),
                    paint, outlinePaint, drawBack);
            drawArea(g2, createSideArea(plotArea, endX,
                    plotArea.getMaxX(), front),
                    paint, outlinePaint, drawFront);
        }
        else if (arc.getAngleExtent() > -180.0) {
            drawArea(g2, createSideArea(plotArea, startX, endX, back),
                    paint, outlinePaint, drawBack);
        }
        else {
            Area[] backSides = new Area[] {
                createSideArea(plotArea, startX, plotArea.getMaxX(), back),
                createSideArea(plotArea, plotArea.getX(), endX, back)
            };
            drawAreaGroups(g2, backSides, drawBack,
                    new Area[] {front}, drawFront, paint, outlinePaint);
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
    double end = start + arc.getAngleExtent();
    double startX = arc.getStartPoint().getX();
    double endX = arc.getEndPoint().getX();

    if (isAngleAtFront(start)) {
        if (isAngleAtBack(end)) {
            drawArea(g2, createSideArea(plotArea, endX,
                    plotArea.getMaxX(), back),
                    paint, outlinePaint, drawBack);
            drawArea(g2, createSideArea(plotArea, startX,
                    plotArea.getMaxX(), front),
                    paint, outlinePaint, drawFront);
        }
        else if (arc.getAngleExtent() < 180.0) {
            drawArea(g2, createSideArea(plotArea, startX, endX, front),
                    paint, outlinePaint, drawFront);
        }
        else {
            Area[] frontSides = new Area[] {
                createSideArea(plotArea, startX, plotArea.getMaxX(), front),
                createSideArea(plotArea, plotArea.getX(), endX, front)
            };
            drawAreaGroups(g2, frontSides, drawFront,
                    new Area[] {back}, drawBack, paint, outlinePaint);
        }
    }
    else {
        if (isAngleAtFront(end)) {
            drawArea(g2, createSideArea(plotArea, plotArea.getX(),
                    startX, back), paint, outlinePaint, drawBack);
            drawArea(g2, createSideArea(plotArea, plotArea.getX(),
                    endX, front), paint, outlinePaint, drawFront);
        }
        else if (arc.getAngleExtent() < 180.0) {
            drawArea(g2, createSideArea(plotArea, endX, startX, back),
                    paint, outlinePaint, drawBack);
        }
        else {
            Area[] backSides = new Area[] {
                createSideArea(plotArea, startX, plotArea.getX(), back),
                createSideArea(plotArea, endX, plotArea.getMaxX(), back)
            };
            drawAreaGroups(g2, backSides, drawBack,
                    new Area[] {front}, drawFront, paint, outlinePaint);
        }
    }
}

private Area createSideArea(Rectangle2D plotArea,
                            double x1,
                            double x2,
                            Area clippingArea) {

    Area side = new Area(new Rectangle2D.Double(
            x1, plotArea.getY(), x2 - x1, plotArea.getHeight()));
    side.intersect(clippingArea);
    return side;
}

private void drawArea(Graphics2D g2,
                      Area area,
                      Paint paint,
                      Paint outlinePaint,
                      boolean visible) {

    if (!visible) {
        return;
    }

    g2.setPaint(paint);
    g2.fill(area);
    g2.setPaint(outlinePaint);
    g2.draw(area);
}

private void drawAreaGroups(Graphics2D g2,
                            Area[] firstGroup,
                            boolean drawFirstGroup,
                            Area[] secondGroup,
                            boolean drawSecondGroup,
                            Paint paint,
                            Paint outlinePaint) {

    g2.setPaint(paint);
    fillAreas(g2, firstGroup, drawFirstGroup);
    fillAreas(g2, secondGroup, drawSecondGroup);

    g2.setPaint(outlinePaint);
    outlineAreas(g2, firstGroup, drawFirstGroup);
    outlineAreas(g2, secondGroup, drawSecondGroup);
}

private void fillAreas(Graphics2D g2, Area[] areas, boolean visible) {
    if (!visible) {
        return;
    }

    int i;
    for (i = 0; i < areas.length; i++) {
        g2.fill(areas[i]);
    }
}

private void outlineAreas(Graphics2D g2, Area[] areas, boolean visible) {
    if (!visible) {
        return;
    }

    int i;
    for (i = 0; i < areas.length; i++) {
        g2.draw(areas[i]);
    }
}