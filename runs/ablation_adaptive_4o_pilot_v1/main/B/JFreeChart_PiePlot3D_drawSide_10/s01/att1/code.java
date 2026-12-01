protected void drawSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, Stroke outlineStroke, boolean drawFront, boolean drawBack) {
    paint = adjustPaintForDarkerSides(paint);

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    g2.setStroke(outlineStroke);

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
                drawSideSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront, true);
            } else {
                drawWrappingSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawFrontToBackSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent > -180.0) {
                drawSideSegment(g2, plotArea, arc, back, paint, outlinePaint, drawBack, false);
            } else {
                drawWrappingSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawBackToFrontSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, false);
        }
    }
}

private void handleAntiClockwiseDrawing(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end, double extent) {
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            if (extent < 180.0) {
                drawSideSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront, true);
            } else {
                drawWrappingSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawFrontToBackSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
        }
    } else {
        if (!isAngleAtFront(end)) {
            if (extent < 180.0) {
                drawSideSegment(g2, plotArea, arc, back, paint, outlinePaint, drawBack, false);
            } else {
                drawWrappingSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawBackToFrontSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, false);
        }
    }
}

private void drawSideSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area sideArea, Paint paint, Paint outlinePaint, boolean draw, boolean isFront) {
    if (draw) {
        Area side = createSideArea(plotArea, arc, isFront);
        side.intersect(sideArea);
        g2.setPaint(paint);
        g2.fill(side);
        g2.setPaint(outlinePaint);
        g2.draw(side);
    }
}

private void drawWrappingSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area primaryArea, Area secondaryArea, Paint paint, Paint outlinePaint, boolean drawPrimary, boolean drawSecondary, boolean isFront) {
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

private void drawFrontToBackSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean isFront) {
    if (drawBack) {
        Area sideBack = createSideArea(plotArea, arc, !isFront);
        sideBack.intersect(back);
        g2.setPaint(paint);
        g2.fill(sideBack);
        g2.setPaint(outlinePaint);
        g2.draw(sideBack);
    }
    if (drawFront) {
        Area sideFront = createSideArea(plotArea, arc, isFront);
        sideFront.intersect(front);
        g2.setPaint(paint);
        g2.fill(sideFront);
        g2.setPaint(outlinePaint);
        g2.draw(sideFront);
    }
}

private void drawBackToFrontSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean isFront) {
    if (drawBack) {
        Area sideBack = createSideArea(plotArea, arc, isFront);
        sideBack.intersect(back);
        g2.setPaint(paint);
        g2.fill(sideBack);
        g2.setPaint(outlinePaint);
        g2.draw(sideBack);
    }
    if (drawFront) {
        Area sideFront = createSideArea(plotArea, arc, !isFront);
        sideFront.intersect(front);
        g2.setPaint(paint);
        g2.fill(sideFront);
        g2.setPaint(outlinePaint);
        g2.draw(sideFront);
    }
}

private Area createSideArea(Rectangle2D plotArea, Arc2D arc, boolean isFront) {
    if (isFront) {
        return new Area(new Rectangle2D.Double(arc.getEndPoint().getX(), plotArea.getY(), arc.getStartPoint().getX() - arc.getEndPoint().getX(), plotArea.getHeight()));
    } else {
        return new Area(new Rectangle2D.Double(arc.getStartPoint().getX(), plotArea.getY(), arc.getEndPoint().getX() - arc.getStartPoint().getX(), plotArea.getHeight()));
    }
}