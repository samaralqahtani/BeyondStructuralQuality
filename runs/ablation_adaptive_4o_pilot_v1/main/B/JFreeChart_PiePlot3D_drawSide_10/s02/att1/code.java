protected void drawSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, Stroke outlineStroke, boolean drawFront, boolean drawBack) {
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
    boolean startAtFront = isAngleAtFront(start);
    boolean endAtFront = isAngleAtFront(end);
    boolean startAtBack = isAngleAtBack(start);
    boolean endAtBack = isAngleAtBack(end);

    if (isClockwise) {
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, startAtFront, endAtFront, startAtBack, endAtBack, extent);
    } else {
        handleCounterClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, startAtFront, endAtFront, startAtBack, endAtBack, extent);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean startAtFront, boolean endAtFront, boolean startAtBack, boolean endAtBack, double extent) {
    if (startAtFront) {
        if (!endAtBack) {
            if (extent > -180.0) {
                drawSegment(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), front, paint, outlinePaint, drawFront);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else if (startAtBack) {
        if (!endAtFront) {
            if (extent > -180.0) {
                drawSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), back, paint, outlinePaint, drawBack);
            } else {
                drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
        }
    }
}

private void handleCounterClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean startAtFront, boolean endAtFront, boolean startAtBack, boolean endAtBack, double extent) {
    if (startAtFront) {
        if (!endAtBack) {
            if (extent < 180.0) {
                drawSegment(g2, plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), front, paint, outlinePaint, drawFront);
            } else {
                drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, false);
        }
    } else if (startAtBack) {
        if (!endAtFront) {
            if (extent < 180.0) {
                drawSegment(g2, plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), back, paint, outlinePaint, drawBack);
            } else {
                drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront);
            }
        } else {
            drawSplitSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, true);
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

private void drawWrappedSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primary, Area secondary, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary) {
    Area side1 = new Area(new Rectangle2D.Double(arc.getStartPoint().getX(), plotArea.getY(), plotArea.getMaxX() - arc.getStartPoint().getX(), plotArea.getHeight()));
    side1.intersect(primary);

    Area side2 = new Area(new Rectangle2D.Double(plotArea.getX(), plotArea.getY(), arc.getEndPoint().getX() - plotArea.getX(), plotArea.getHeight()));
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

private void drawSplitSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primary, Area secondary, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isClockwise) {
    double startX = isClockwise ? plotArea.getX() : arc.getStartPoint().getX();
    double endX = isClockwise ? arc.getEndPoint().getX() : plotArea.getMaxX();

    if (drawSecondary) {
        Area sideSecondary = new Area(new Rectangle2D.Double(startX, plotArea.getY(), endX - startX, plotArea.getHeight()));
        sideSecondary.intersect(secondary);
        g2.setPaint(paint);
        g2.fill(sideSecondary);
        g2.setPaint(outlinePaint);
        g2.draw(sideSecondary);
    }

    if (drawPrimary) {
        Area sidePrimary = new Area(new Rectangle2D.Double(startX, plotArea.getY(), endX - startX, plotArea.getHeight()));
        sidePrimary.intersect(primary);
        g2.setPaint(paint);
        g2.fill(sidePrimary);
        g2.setPaint(outlinePaint);
        g2.draw(sidePrimary);
    }
}