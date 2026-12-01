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
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end, extent);
    } else if (extent > 0.0) {
        handleAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end, extent);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                             Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack,
                             double start, double end, double extent) {

    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent > -180.0) {
                drawSideSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront, true);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent > -180.0) {
                drawSideSegment(g2, plotArea, arc, back, paint, outlinePaint, drawBack, false);
            } else {
                drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
        }
    }
}

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                 Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack,
                                 double start, double end, double extent) {

    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent < 180.0) {
                drawSideSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront, true);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent < 180.0) {
                drawSideSegment(g2, plotArea, arc, back, paint, outlinePaint, drawBack, false);
            } else {
                drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
        }
    }
}

private void drawSideSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area area,
                             Paint paint, Paint outlinePaint, boolean draw, boolean isFront) {
    if (draw) {
        Area side = createSideArea(plotArea, arc, isFront);
        side.intersect(area);
        g2.setPaint(paint);
        g2.fill(side);
        g2.setPaint(outlinePaint);
        g2.draw(side);
    }
}

private void drawWrappedSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primaryArea, Area secondaryArea,
                                Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFront) {
    Area side1 = createSideArea(plotArea, arc, isFront);
    side1.intersect(primaryArea);

    Area side2 = createSideArea(plotArea, arc, !isFront);
    side2.intersect(primaryArea);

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

private void drawSplitSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primaryArea, Area secondaryArea,
                              Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFront) {
    if (drawSecondary) {
        Area side2 = createSideArea(plotArea, arc, !isFront);
        side2.intersect(secondaryArea);
        g2.setPaint(paint);
        g2.fill(side2);
        g2.setPaint(outlinePaint);
        g2.draw(side2);
    }

    if (drawPrimary) {
        Area side1 = createSideArea(plotArea, arc, isFront);
        side1.intersect(primaryArea);
        g2.setPaint(paint);
        g2.fill(side1);
        g2.setPaint(outlinePaint);
        g2.draw(side1);
    }
}

private Area createSideArea(Rectangle2D plotArea, Arc2D arc, boolean isFront) {
    double x1 = isFront ? arc.getStartPoint().getX() : arc.getEndPoint().getX();
    double x2 = isFront ? arc.getEndPoint().getX() : arc.getStartPoint().getX();
    return new Area(new Rectangle2D.Double(x1, plotArea.getY(), x2 - x1, plotArea.getHeight()));
}