protected void drawSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, Stroke outlineStroke, boolean drawFront, boolean drawBack) {
    paint = adjustPaintForDarkerSides(paint);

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

private Paint adjustPaintForDarkerSides(Paint paint) {
    if (getDarkerSides() && paint instanceof Color) {
        return ((Color) paint).darker();
    }
    return paint;
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, double extent) {
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent > -180.0) {
                drawSegment(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), front, paint, outlinePaint, drawFront);
            } else {
                drawWrappedSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, back, paint, outlinePaint, drawFront, drawBack);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent > -180.0) {
                drawSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), back, paint, outlinePaint, drawBack);
            } else {
                drawWrappedSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), back, front, paint, outlinePaint, drawBack, drawFront);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), back, front, paint, outlinePaint, drawBack, drawFront);
        }
    }
}

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, double extent) {
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent < 180.0) {
                drawSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, paint, outlinePaint, drawFront);
            } else {
                drawWrappedSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, back, paint, outlinePaint, drawFront, drawBack);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent < 180.0) {
                drawSegment(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), back, paint, outlinePaint, drawBack);
            } else {
                drawWrappedSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), back, front, paint, outlinePaint, drawBack, drawFront);
            }
        } else {
            drawFrontAndBackSegments(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), back, front, paint, outlinePaint, drawBack, drawFront);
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

private void drawWrappedSegment(Graphics2D g2, Rectangle2D plotArea, double startX, double endX, Area primaryArea, Area secondaryArea, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary) {
    Area side1 = new Area(new Rectangle2D.Double(startX, plotArea.getY(), plotArea.getMaxX() - startX, plotArea.getHeight()));
    side1.intersect(primaryArea);

    Area side2 = new Area(new Rectangle2D.Double(plotArea.getX(), plotArea.getY(), endX - plotArea.getX(), plotArea.getHeight()));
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

private void drawFrontAndBackSegments(Graphics2D g2, Rectangle2D plotArea, double startX, double endX, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    if (drawBack) {
        drawSegment(g2, plotArea, plotArea.getX(), endX, back, paint, outlinePaint, true);
    }

    if (drawFront) {
        drawSegment(g2, plotArea, plotArea.getX(), startX, front, paint, outlinePaint, true);
    }
}