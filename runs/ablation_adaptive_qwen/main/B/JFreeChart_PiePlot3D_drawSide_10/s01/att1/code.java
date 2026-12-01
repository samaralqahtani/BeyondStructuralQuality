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

    if (extent < 0.0) {
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, 
                        start, end, extent, drawFront, drawBack);
    } else if (extent > 0.0) {
        handleAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, 
                           start, end, extent, drawFront, drawBack);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                           Area front, Area back, Paint paint, Paint outlinePaint,
                           double start, double end, double extent,
                           boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            handleFrontToFront(g2, plotArea, arc, front, back, paint, outlinePaint,
                              extent, drawFront, drawBack);
        } else {
            handleFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint,
                             drawFront, drawBack);
        }
    } else {
        if (!isAngleAtFront(end)) {
            handleBackToBack(g2, plotArea, arc, front, back, paint, outlinePaint,
                           extent, drawFront, drawBack);
        } else {
            handleBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint,
                             drawFront, drawBack);
        }
    }
}

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                               Area front, Area back, Paint paint, Paint outlinePaint,
                               double start, double end, double extent,
                               boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            handleFrontToFrontACW(g2, plotArea, arc, front, back, paint, outlinePaint,
                                 extent, drawFront, drawBack);
        } else {
            handleFrontToBackACW(g2, plotArea, arc, front, back, paint, outlinePaint,
                                drawFront, drawBack);
        }
    } else {
        if (!isAngleAtFront(end)) {
            handleBackToBackACW(g2, plotArea, arc, front, back, paint, outlinePaint,
                               extent, drawFront, drawBack);
        } else {
            handleBackToFrontACW(g2, plotArea, arc, front, back, paint, outlinePaint,
                                drawFront, drawBack);
        }
    }
}

private void handleFrontToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                               Area front, Area back, Paint paint, Paint outlinePaint,
                               double extent, boolean drawFront, boolean drawBack) {
    if (extent > -180.0) {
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
    } else {
        drawFullWrap(g2, plotArea, arc, front, back, paint, outlinePaint,
                    drawFront, drawBack, true);
    }
}

private void handleFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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

private void handleBackToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                            Area front, Area back, Paint paint, Paint outlinePaint,
                            double extent, boolean drawFront, boolean drawBack) {
    if (extent > -180.0) {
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
    } else {
        drawFullWrap(g2, plotArea, arc, back, front, paint, outlinePaint,
                    drawBack, drawFront, false);
    }
}

private void handleBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                             Area front, Area back, Paint paint, Paint outlinePaint,
                             boolean drawFront, boolean drawBack) {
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

private void handleFrontToFrontACW(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                  Area front, Area back, Paint paint, Paint outlinePaint,
                                  double extent, boolean drawFront, boolean drawBack) {
    if (extent < 180.0) {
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
    } else {
        drawFullWrap(g2, plotArea, arc, front, back, paint, outlinePaint,
                    drawFront, drawBack, true);
    }
}

private void handleFrontToBackACW(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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

private void handleBackToBackACW(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                               Area front, Area back, Paint paint, Paint outlinePaint,
                               double extent, boolean drawFront, boolean drawBack) {
    if (extent < 180.0) {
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
    } else {
        drawFullWrap(g2, plotArea, arc, back, front, paint, outlinePaint,
                    drawBack, drawFront, false);
    }
}

private void handleBackToFrontACW(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                Area front, Area back, Paint paint, Paint outlinePaint,
                                boolean drawFront, boolean drawBack) {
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

private void drawFullWrap(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                         Area primaryArea, Area secondaryArea, Paint paint, Paint outlinePaint,
                         boolean drawPrimary, boolean drawSecondary, boolean isFrontPrimary) {
    
    double startX = isFrontPrimary ? arc.getStartPoint().getX() : arc.getEndPoint().getX();
    double endX = isFrontPrimary ? arc.getEndPoint().getX() : arc.getStartPoint().getX();
    
    Area side1 = new Area(new Rectangle2D.Double(
            startX, plotArea.getY(),
            plotArea.getMaxX() - startX,
            plotArea.getHeight()));
    side1.intersect(primaryArea);

    Area side2 = new Area(new Rectangle2D.Double(
            plotArea.getX(), plotArea.getY(),
            endX - plotArea.getX(),
            plotArea.getHeight()));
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