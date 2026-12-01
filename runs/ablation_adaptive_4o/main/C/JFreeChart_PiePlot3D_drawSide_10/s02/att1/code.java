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

    if (extent == 0.0) {
        return;
    }

    boolean isClockwise = extent < 0.0;
    boolean startsAtFront = isAngleAtFront(start);
    boolean endsAtFront = isAngleAtFront(end);
    boolean startsAtBack = isAngleAtBack(start);
    boolean endsAtBack = isAngleAtBack(end);

    if (isClockwise) {
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, extent, end, startsAtFront, endsAtFront, startsAtBack, endsAtBack);
    } else {
        handleAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, extent, end, startsAtFront, endsAtFront, startsAtBack, endsAtBack);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double extent, double end, boolean startsAtFront, boolean endsAtFront, boolean startsAtBack, boolean endsAtBack) {
    if (startsAtFront) {
        if (!endsAtBack) {
            if (extent > -180.0) {
                drawSideSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront, true);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!endsAtFront) {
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

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double extent, double end, boolean startsAtFront, boolean endsAtFront, boolean startsAtBack, boolean endsAtBack) {
    if (startsAtFront) {
        if (!endsAtBack) {
            if (extent < 180.0) {
                drawSideSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront, true);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!endsAtFront) {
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

private void drawSideSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area sideArea, Paint paint, Paint outlinePaint, boolean draw, boolean isFront) {
    if (!draw) return;

    Area side = new Area(new Rectangle2D.Double(
            isFront ? arc.getEndPoint().getX() : arc.getStartPoint().getX(),
            plotArea.getY(),
            Math.abs(arc.getStartPoint().getX() - arc.getEndPoint().getX()),
            plotArea.getHeight()
    ));
    side.intersect(sideArea);
    g2.setPaint(paint);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.draw(side);
}

private void drawWrappedSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primaryArea, Area secondaryArea, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFront) {
    Area side1 = new Area(new Rectangle2D.Double(
            isFront ? plotArea.getX() : arc.getStartPoint().getX(),
            plotArea.getY(),
            isFront ? arc.getStartPoint().getX() - plotArea.getX() : plotArea.getMaxX() - arc.getStartPoint().getX(),
            plotArea.getHeight()
    ));
    side1.intersect(primaryArea);

    Area side2 = new Area(new Rectangle2D.Double(
            isFront ? arc.getEndPoint().getX() : plotArea.getX(),
            plotArea.getY(),
            isFront ? plotArea.getMaxX() - arc.getEndPoint().getX() : arc.getEndPoint().getX() - plotArea.getX(),
            plotArea.getHeight()
    ));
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

private void drawSplitSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primaryArea, Area secondaryArea, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFront) {
    if (drawSecondary) {
        Area sideSecondary = new Area(new Rectangle2D.Double(
                isFront ? plotArea.getX() : arc.getStartPoint().getX(),
                plotArea.getY(),
                isFront ? arc.getEndPoint().getX() - plotArea.getX() : plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()
        ));
        sideSecondary.intersect(secondaryArea);
        g2.setPaint(paint);
        g2.fill(sideSecondary);
        g2.setPaint(outlinePaint);
        g2.draw(sideSecondary);
    }

    if (drawPrimary) {
        Area sidePrimary = new Area(new Rectangle2D.Double(
                isFront ? arc.getStartPoint().getX() : plotArea.getX(),
                plotArea.getY(),
                isFront ? plotArea.getMaxX() - arc.getStartPoint().getX() : arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()
        ));
        sidePrimary.intersect(primaryArea);
        g2.setPaint(paint);
        g2.fill(sidePrimary);
        g2.setPaint(outlinePaint);
        g2.draw(sidePrimary);
    }
}