protected void drawSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, Stroke outlineStroke, boolean drawFront, boolean drawBack) {
    if (getDarkerSides() && paint instanceof Color) {
        paint = ((Color) paint).darker();
    }

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    g2.setStroke(outlineStroke);

    if (extent == 0.0) {
        return; // No drawing needed for zero extent
    }

    boolean clockwise = extent < 0.0;
    boolean startsAtFront = isAngleAtFront(start);
    boolean endsAtFront = isAngleAtFront(end);
    boolean startsAtBack = !startsAtFront;
    boolean endsAtBack = !endsAtFront;
    boolean wrapsAround = Math.abs(extent) > 180.0;

    if (clockwise) {
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, startsAtFront, endsAtFront, startsAtBack, endsAtBack, wrapsAround);
    } else {
        handleAnticlockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, startsAtFront, endsAtFront, startsAtBack, endsAtBack, wrapsAround);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean startsAtFront, boolean endsAtFront, boolean startsAtBack, boolean endsAtBack, boolean wrapsAround) {
    if (startsAtFront) {
        if (endsAtFront) {
            drawFrontOrWrapAround(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, wrapsAround, true);
        } else {
            drawFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else if (startsAtBack) {
        if (endsAtBack) {
            drawBackOrWrapAround(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, wrapsAround, true);
        } else {
            drawBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    }
}

private void handleAnticlockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean startsAtFront, boolean endsAtFront, boolean startsAtBack, boolean endsAtBack, boolean wrapsAround) {
    if (startsAtFront) {
        if (endsAtFront) {
            drawFrontOrWrapAround(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, wrapsAround, false);
        } else {
            drawFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else if (startsAtBack) {
        if (endsAtBack) {
            drawBackOrWrapAround(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, wrapsAround, false);
        } else {
            drawBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    }
}

private void drawFrontOrWrapAround(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean wrapsAround, boolean clockwise) {
    if (!wrapsAround) {
        if (drawFront) {
            Area side = createArea(plotArea, arc.getEndPoint().getX(), arc.getStartPoint().getX(), front);
            fillAndDraw(g2, side, paint, outlinePaint);
        }
    } else {
        Area side1 = createArea(plotArea, plotArea.getX(), arc.getStartPoint().getX(), front);
        Area side2 = createArea(plotArea, arc.getEndPoint().getX(), plotArea.getMaxX(), front);

        if (drawFront) {
            fillAndDraw(g2, side1, paint, outlinePaint);
            fillAndDraw(g2, side2, paint, outlinePaint);
        }

        if (drawBack) {
            fillAndDraw(g2, back, paint, outlinePaint);
        }
    }
}

private void drawBackOrWrapAround(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean wrapsAround, boolean clockwise) {
    if (!wrapsAround) {
        if (drawBack) {
            Area side = createArea(plotArea, arc.getStartPoint().getX(), arc.getEndPoint().getX(), back);
            fillAndDraw(g2, side, paint, outlinePaint);
        }
    } else {
        Area side1 = createArea(plotArea, arc.getStartPoint().getX(), plotArea.getMaxX(), back);
        Area side2 = createArea(plotArea, plotArea.getX(), arc.getEndPoint().getX(), back);

        if (drawBack) {
            fillAndDraw(g2, side1, paint, outlinePaint);
            fillAndDraw(g2, side2, paint, outlinePaint);
        }

        if (drawFront) {
            fillAndDraw(g2, front, paint, outlinePaint);
        }
    }
}

private void drawFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area sideBack = createArea(plotArea, plotArea.getX(), arc.getEndPoint().getX(), back);
        fillAndDraw(g2, sideBack, paint, outlinePaint);
    }

    if (drawFront) {
        Area sideFront = createArea(plotArea, plotArea.getX(), arc.getStartPoint().getX(), front);
        fillAndDraw(g2, sideFront, paint, outlinePaint);
    }
}

private void drawBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area sideBack = createArea(plotArea, arc.getStartPoint().getX(), plotArea.getMaxX(), back);
        fillAndDraw(g2, sideBack, paint, outlinePaint);
    }

    if (drawFront) {
        Area sideFront = createArea(plotArea, arc.getEndPoint().getX(), plotArea.getMaxX(), front);
        fillAndDraw(g2, sideFront, paint, outlinePaint);
    }
}

private Area createArea(Rectangle2D plotArea, double x1, double x2, Area intersectArea) {
    Area side = new Area(new Rectangle2D.Double(x1, plotArea.getY(), x2 - x1, plotArea.getHeight()));
    side.intersect(intersectArea);
    return side;
}

private void fillAndDraw(Graphics2D g2, Area area, Paint fillPaint, Paint outlinePaint) {
    g2.setPaint(fillPaint);
    g2.fill(area);
    g2.setPaint(outlinePaint);
    g2.draw(area);
}