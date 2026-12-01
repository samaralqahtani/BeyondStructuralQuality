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

    if (getDarkerSides()) {
        if (paint instanceof Color) {
            Color c = (Color) paint;
            c = c.darker();
            paint = c;
        }
    }

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();
    double end = start + extent;

    g2.setStroke(outlineStroke);

    // Handle clockwise charts (negative extent)
    if (extent < 0.0) {
        handleClockwiseChart(g2, plotArea, arc, front, back, paint, outlinePaint, 
                           start, end, extent, drawFront, drawBack);
    }
    // Handle anticlockwise charts (positive extent)
    else if (extent > 0.0) {
        handleAnticlockwiseChart(g2, plotArea, arc, front, back, paint, outlinePaint, 
                               start, end, extent, drawFront, drawBack);
    }
}

private void handleClockwiseChart(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                  Area front, Area back, Paint paint, Paint outlinePaint,
                                  double start, double end, double extent,
                                  boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {  // start at front
        if (!isAngleAtBack(end)) {
            handleClockwiseFrontToFront(g2, plotArea, arc, front, back, paint, outlinePaint,
                                       extent, drawFront, drawBack);
        } else {
            handleClockwiseFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint,
                                     drawFront, drawBack);
        }
    } else {  // start at back
        if (!isAngleAtFront(end)) {
            handleClockwiseBackToBack(g2, plotArea, arc, front, back, paint, outlinePaint,
                                    extent, drawBack, drawFront);
        } else {
            handleClockwiseBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint,
                                     drawBack, drawFront);
        }
    }
}

private void handleAnticlockwiseChart(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                      Area front, Area back, Paint paint, Paint outlinePaint,
                                      double start, double end, double extent,
                                      boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {  // start at front
        if (!isAngleAtBack(end)) {
            handleAnticlockwiseFrontToFront(g2, plotArea, arc, front, back, paint, outlinePaint,
                                          extent, drawFront, drawBack);
        } else {
            handleAnticlockwiseFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint,
                                         drawFront, drawBack);
        }
    } else {  // start at back
        if (!isAngleAtFront(end)) {
            handleAnticlockwiseBackToBack(g2, plotArea, arc, front, back, paint, outlinePaint,
                                        extent, drawBack, drawFront);
        } else {
            handleAnticlockwiseBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint,
                                         drawBack, drawFront);
        }
    }
}

private void handleClockwiseFrontToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                          Area front, Area back, Paint paint, Paint outlinePaint,
                                          double extent, boolean drawFront, boolean drawBack) {
    if (extent > -180.0) {  // entirely at front
        if (drawFront) {
            Area side = new Area(new Rectangle2D.Double(
                    arc.getEndPoint().getX(), plotArea.getY(),
                    arc.getStartPoint().getX() - arc.getEndPoint().getX(),
                    plotArea.getHeight()));
            side.intersect(front);
            g2.setPaint(paint);
            g2.fill(side);
            g2.setPaint(outlinePaint);
            g2.draw(side);
        }
    } else {  // wraps around back and finishes at front
        drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint,
                          drawFront, drawBack, true);
    }
}

private void handleClockwiseFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                        Area front, Area back, Paint paint, Paint outlinePaint,
                                        boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area side2 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side2.intersect(back);
        g2.setPaint(paint);
        g2.fill(side2);
        g2.setPaint(outlinePaint);
        g2.draw(side2);
    }

    if (drawFront) {
        Area side1 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getStartPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side1.intersect(front);
        g2.setPaint(paint);
        g2.fill(side1);
        g2.setPaint(outlinePaint);
        g2.draw(side1);
    }
}

private void handleClockwiseBackToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                        Area front, Area back, Paint paint, Paint outlinePaint,
                                        double extent, boolean drawBack, boolean drawFront) {
    if (extent > -180.0) {  // whole segment stays at back
        if (drawBack) {
            Area side = new Area(new Rectangle2D.Double(
                    arc.getStartPoint().getX(), plotArea.getY(),
                    arc.getEndPoint().getX() - arc.getStartPoint().getX(),
                    plotArea.getHeight()));
            side.intersect(back);
            g2.setPaint(paint);
            g2.fill(side);
            g2.setPaint(outlinePaint);
            g2.draw(side);
        }
    } else {  // wraps around front and finishes at back
        drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint,
                          drawBack, drawFront, false);
    }
}

private void handleClockwiseBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                         Area front, Area back, Paint paint, Paint outlinePaint,
                                         boolean drawBack, boolean drawFront) {
    if (drawBack) {
        Area side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(back);
        g2.setPaint(paint);
        g2.fill(side1);
        g2.setPaint(outlinePaint);
        g2.draw(side1);
    }

    if (drawFront) {
        Area side2 = new Area(new Rectangle2D.Double(
                arc.getEndPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        side2.intersect(front);
        g2.setPaint(paint);
        g2.fill(side2);
        g2.setPaint(outlinePaint);
        g2.draw(side2);
    }
}

private void handleAnticlockwiseFrontToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                             Area front, Area back, Paint paint, Paint outlinePaint,
                                             double extent, boolean drawFront, boolean drawBack) {
    if (extent < 180.0) {  // only at front
        if (drawFront) {
            Area side = new Area(new Rectangle2D.Double(
                    arc.getStartPoint().getX(), plotArea.getY(),
                    arc.getEndPoint().getX() - arc.getStartPoint().getX(),
                    plotArea.getHeight()));
            side.intersect(front);
            g2.setPaint(paint);
            g2.fill(side);
            g2.setPaint(outlinePaint);
            g2.draw(side);
        }
    } else {  // wraps around back
        drawWrappedSegment(g2, plotArea, arc, front, back, paint, outlinePaint,
                          drawFront, drawBack, true);
    }
}

private void handleAnticlockwiseFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                             Area front, Area back, Paint paint, Paint outlinePaint,
                                             boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area side2 = new Area(new Rectangle2D.Double(
                arc.getEndPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        side2.intersect(back);
        g2.setPaint(paint);
        g2.fill(side2);
        g2.setPaint(outlinePaint);
        g2.draw(side2);
    }

    if (drawFront) {
        Area side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(front);
        g2.setPaint(paint);
        g2.fill(side1);
        g2.setPaint(outlinePaint);
        g2.draw(side1);
    }
}

private void handleAnticlockwiseBackToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                           Area front, Area back, Paint paint, Paint outlinePaint,
                                           double extent, boolean drawBack, boolean drawFront) {
    if (extent < 180.0) {  // only at back
        if (drawBack) {
            Area side = new Area(new Rectangle2D.Double(
                    arc.getEndPoint().getX(), plotArea.getY(),
                    arc.getStartPoint().getX() - arc.getEndPoint().getX(),
                    plotArea.getHeight()));
            side.intersect(back);
            g2.setPaint(paint);
            g2.fill(side);
            g2.setPaint(outlinePaint);
            g2.draw(side);
        }
    } else {  // wraps around front
        drawWrappedSegment(g2, plotArea, arc, back, front, paint, outlinePaint,
                          drawBack, drawFront, false);
    }
}

private void handleAnticlockwiseBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                             Area front, Area back, Paint paint, Paint outlinePaint,
                                             boolean drawBack, boolean drawFront) {
    if (drawBack) {
        Area side1 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getStartPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side1.intersect(back);
        g2.setPaint(paint);
        g2.fill(side1);
        g2.setPaint(outlinePaint);
        g2.draw(side1);
    }

    if (drawFront) {
        Area side2 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side2.intersect(front);
        g2.setPaint(paint);
        g2.fill(side2);
        g2.setPaint(outlinePaint);
        g2.draw(side2);
    }
}

private void drawWrappedSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                Area primaryArea, Area secondaryArea, 
                                Paint paint, Paint outlinePaint,
                                boolean drawPrimary, boolean drawSecondary, 
                                boolean isFrontPrimary) {
    Area side1, side2;
    
    if (isFrontPrimary) {
        side1 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getStartPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side1.intersect(primaryArea);

        side2 = new Area(new Rectangle2D.Double(
                arc.getEndPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        side2.intersect(primaryArea);
    } else {
        side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(primaryArea);

        side2 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side2.intersect(primaryArea);
    }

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