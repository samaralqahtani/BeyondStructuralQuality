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

    g2.setStroke(outlineStroke);

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    boolean isClockwise = extent < 0.0;

    boolean startsAtFront = isAngleAtFront(start);
    boolean endsAtBack = isAngleAtBack(end);

    if (startsAtFront) {
        drawFrontSide(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, isClockwise, endsAtBack);
    } else {
        drawBackSide(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, isClockwise, endsAtBack);
    }
}

private void drawFrontSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean isClockwise, boolean endsAtBack) {
    if (isClockwise) {
        drawClockwiseFrontSide(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, endsAtBack);
    } else {
        drawAntiClockwiseFrontSide(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, endsAtBack);
    }
}

private void drawBackSide(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back, Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack, boolean isClockwise, boolean endsAtFront) {
    if (isClockwise) {
        drawClockwiseBackSide(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, endsAtFront);
    } else {
        drawAntiClockwiseBackSide(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, endsAtFront);
    }
}

// Implement the methods drawClockwiseFrontSide, drawAntiClockwiseFrontSide, drawClockwiseBackSide, drawAntiClockwiseBackSide
// These methods will contain the specific logic for each case, reducing the complexity of the original method.