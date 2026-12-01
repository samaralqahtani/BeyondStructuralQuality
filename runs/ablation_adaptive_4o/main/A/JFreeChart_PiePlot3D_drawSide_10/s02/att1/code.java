protected void drawSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, Stroke outlineStroke, boolean drawFront, boolean drawBack) {
    paint = adjustPaintForDarkerSides(paint);
    g2.setStroke(outlineStroke);

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    if (extent < 0.0) {
        handleClockwiseDrawing(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end, extent);
    } else if (extent > 0.0) {
        handleAntiClockwiseDrawing(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end, extent);
    }
}

private Paint adjustPaintForDarkerSides(Paint paint) {
    if (getDarkerSides() && paint instanceof Color) {
        return ((Color) paint).darker();
    }
    return paint;
}

private void handleClockwiseDrawing(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, double extent) {
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent > -180.0) {
                drawSegment(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), front, paint, outlinePaint, drawFront);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent > -180.0) {
                drawSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), back, paint, outlinePaint, drawBack);
            } else {
                drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
        }
    }
}

private void handleAntiClockwiseDrawing(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, double extent) {
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent < 180.0) {
                drawSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, paint, outlinePaint, drawFront);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent < 180.0) {
                drawSegment(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), back, paint, outlinePaint, drawBack);
            } else {
                drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
        }
    }
}

private void drawSegment(Graphics2D g2, Rectangle2D plotArea, double startX, double endX, Area area, Paint paint, Paint outlinePaint, boolean draw) {
    if (!draw) return;

    Area side = new Area(new Rectangle2D.Double(startX, plotArea.getY(), endX - startX, plotArea.getHeight()));
    side.intersect(area);
    g2.setPaint(paint);
    g2.fill(side);
    g2.setPaint(outlinePaint);
    g2.draw(side);
}

private void drawWrappedSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primary, Area secondary, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFrontFirst) {
    Area side1 = new Area(new Rectangle2D.Double(
            isFrontFirst ? plotArea.getX() : arc.getStartPoint().getX(),
            plotArea.getY(),
            isFrontFirst ? arc.getStartPoint().getX() - plotArea.getX() : plotArea.getMaxX() - arc.getStartPoint().getX(),
            plotArea.getHeight()));
    side1.intersect(primary);

    Area side2 = new Area(new Rectangle2D.Double(
            isFrontFirst ? arc.getEndPoint().getX() : plotArea.getX(),
            plotArea.getY(),
            isFrontFirst ? plotArea.getMaxX() - arc.getEndPoint().getX() : arc.getEndPoint().getX() - plotArea.getX(),
            plotArea.getHeight()));
    side2.intersect(primary);

    g2.setPaint(paint);
    if (drawPrimary) {
        g2.fill(side1);
        g2.fill(side2);
    }
    if (drawSecondary) {
        g2.fill(secondary);
    }

    g2.setPaint(outlinePaint);
    if (drawPrimary) {
        g2.draw(side1);
        g2.draw(side2);
    }
    if (drawSecondary) {
        g2.draw(secondary);
    }
}

private void drawFrontAndBackSegments(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primary, Area secondary, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFrontFirst) {
    if (drawSecondary) {
        Area sideSecondary = new Area(new Rectangle2D.Double(
                isFrontFirst ? plotArea.getX() : arc.getEndPoint().getX(),
                plotArea.getY(),
                isFrontFirst ? arc.getEndPoint().getX() - plotArea.getX() : plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        sideSecondary.intersect(secondary);
        g2.setPaint(paint);
        g2.fill(sideSecondary);
        g2.setPaint(outlinePaint);
        g2.draw(sideSecondary);
    }

    if (drawPrimary) {
        Area sidePrimary = new Area(new Rectangle2D.Double(
                isFrontFirst ? arc.getStartPoint().getX() : plotArea.getX(),
                plotArea.getY(),
                isFrontFirst ? plotArea.getMaxX() - arc.getStartPoint().getX() : arc.getStartPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        sidePrimary.intersect(primary);
        g2.setPaint(paint);
        g2.fill(sidePrimary);
        g2.setPaint(outlinePaint);
        g2.draw(sidePrimary);
    }
}