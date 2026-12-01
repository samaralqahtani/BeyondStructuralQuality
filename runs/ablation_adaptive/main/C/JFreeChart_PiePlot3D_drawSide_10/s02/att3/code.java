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
        drawClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end);
    } else if (extent > 0.0) {
        drawAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end);
    }
}

private void drawClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end) {
    boolean isStartAtFront = isAngleAtFront(start);
    boolean isEndAtBack = isAngleAtBack(end);
    if (isStartAtFront) {
        if (!isEndAtBack) {
            drawFrontClockwise(g2, plotArea, arc, front, paint, outlinePaint, drawFront, start, end);
        } else {
            drawBackToFrontClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end);
        }
    } else {
        if (!isEndAtBack) {
            drawBackClockwise(g2, plotArea, arc, back, paint, outlinePaint, drawBack, start, end);
        } else {
            drawFrontToBackClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end);
        }
    }
}

private void drawAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, double start, double end) {
    boolean isStartAtFront = isAngleAtFront(start);
    boolean isEndAtBack = isAngleAtBack(end);
    if (isStartAtFront) {
        if (!isEndAtBack) {
            drawFrontAntiClockwise(g2, plotArea, arc, front, paint, outlinePaint, drawFront, start, end);
        } else {
            drawBackToFrontAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end);
        }
    } else {
        if (!isEndAtBack) {
            drawBackAntiClockwise(g2, plotArea, arc, back, paint, outlinePaint, drawBack, start, end);
        } else {
            drawFrontToBackAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, end);
        }
    }
}

// Implement the methods drawFrontClockwise, drawBackToFrontClockwise, drawBackClockwise, drawFrontToBackClockwise, 
// drawFrontAntiClockwise, drawBackToFrontAntiClockwise, drawBackAntiClockwise, drawFrontToBackAntiClockwise
// Each of these methods will contain the specific logic for each case, reducing the complexity of the original method.