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

    // for CLOCKWISE charts, the extent will be negative...
    if (extent < 0.0) {
        handleClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, 
                       start, extent, end, drawFront, drawBack);
    } else if (extent > 0.0) {  // the pie sections are arranged ANTICLOCKWISE
        handleAntiClockwise(g2, plotArea, arc, front, back, paint, outlinePaint, 
                           start, extent, end, drawFront, drawBack);
    }
}

private void handleClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, 
                            Area front, Area back, Paint paint, Paint outlinePaint,
                            double start, double extent, double end, 
                            boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {  // start at front
        if (!isAngleAtBack(end)) {
            handleFrontToFront(g2, plotArea, arc, front, back, paint, outlinePaint, 
                              extent, drawFront, drawBack);
        } else {  // starts at the front, finishes at the back
            handleFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint, 
                             drawFront, drawBack);
        }
    } else {  // the segment starts at the back
        if (!isAngleAtFront(end)) {
            handleBackToBack(g2, plotArea, arc, front, back, paint, outlinePaint, 
                            extent, drawBack, drawFront);
        } else {  // starts at back, finishes at front
            handleBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint, 
                             drawBack, drawFront);
        }
    }
}

private void handleAntiClockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                Area front, Area back, Paint paint, Paint outlinePaint,
                                double start, double extent, double end,
                                boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {  // segment starts at the front
        if (!isAngleAtBack(end)) {  // and finishes at the front
            handleFrontToFrontAC(g2, plotArea, arc, front, back, paint, outlinePaint,
                                extent, drawFront, drawBack);
        } else {  // segments starts at front and finishes at back...
            handleFrontToBackAC(g2, plotArea, arc, front, back, paint, outlinePaint,
                               drawBack, drawFront);
        }
    } else {  // segment starts at back
        if (!isAngleAtFront(end)) {
            handleBackToBackAC(g2, plotArea, arc, front, back, paint, outlinePaint,
                              extent, drawBack, drawFront);
        } else {  // starts at the back and finishes at the front
            handleBackToFrontAC(g2, plotArea, arc, front, back, paint, outlinePaint,
                               drawBack, drawFront);
        }
    }
}

private void handleFrontToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                               Area front, Area back, Paint paint, Paint outlinePaint,
                               double extent, boolean drawFront, boolean drawBack) {
    if (extent > -180.0) {  // the segment is entirely at the front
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
    } else {  // the segment starts at the front, and wraps all the way around
        Area side1 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getStartPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side1.intersect(front);

        Area side2 = new Area(new Rectangle2D.Double(
                arc.getEndPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        side2.intersect(front);

        g2.setPaint(paint);
        if (drawFront) {
            g2.fill(side1);
            g2.fill(side2);
        }

        if (drawBack) {
            g2.fill(back);
        }

        g2.setPaint(outlinePaint);
        if (drawFront) {
            g2.draw(side1);
            g2.draw(side2);
        }

        if (drawBack) {
            g2.draw(back);
        }
    }
}

private void handleFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                               Area front, Area back, Paint paint, Paint outlinePaint,
                               boolean drawBack, boolean drawFront) {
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
                             double extent, boolean drawBack, boolean drawFront) {
    if (extent > -180.0) {  // whole segment stays at the back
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
    } else {  // starts at the back, wraps around front, and finishes at back again
        Area side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(back);

        Area side2 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side2.intersect(back);

        g2.setPaint(paint);
        if (drawBack) {
            g2.fill(side1);
            g2.fill(side2);
        }

        if (drawFront) {
            g2.fill(front);
        }

        g2.setPaint(outlinePaint);
        if (drawBack) {
            g2.draw(side1);
            g2.draw(side2);
        }

        if (drawFront) {
            g2.draw(front);
        }
    }
}

private void handleBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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

private void handleFrontToFrontAC(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                 Area front, Area back, Paint paint, Paint outlinePaint,
                                 double extent, boolean drawFront, boolean drawBack) {
    if (extent < 180.0) {  // segment only occupies the front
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
    } else {  // segments wraps right around the back...
        Area side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(front);

        Area side2 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side2.intersect(front);

        g2.setPaint(paint);
        if (drawFront) {
            g2.fill(side1);
            g2.fill(side2);
        }

        if (drawBack) {
            g2.fill(back);
        }

        g2.setPaint(outlinePaint);
        if (drawFront) {
            g2.draw(side1);
            g2.draw(side2);
        }

        if (drawBack) {
            g2.draw(back);
        }
    }
}

private void handleFrontToBackAC(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                Area front, Area back, Paint paint, Paint outlinePaint,
                                boolean drawBack, boolean drawFront) {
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

private void handleBackToBackAC(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                               Area front, Area back, Paint paint, Paint outlinePaint,
                               double extent, boolean drawBack, boolean drawFront) {
    if (extent < 180.0) {  // and finishes at back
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
    } else {  // starts at back and wraps right around to the back again
        Area side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(back);

        Area side2 = new Area(new Rectangle2D.Double(
                arc.getEndPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        side2.intersect(back);

        g2.setPaint(paint);
        if (drawBack) {
            g2.fill(side1);
            g2.fill(side2);
        }

        if (drawFront) {
            g2.fill(front);
        }

        g2.setPaint(outlinePaint);
        if (drawBack) {
            g2.draw(side1);
            g2.draw(side2);
        }

        if (drawFront) {
            g2.draw(front);
        }
    }
}

private void handleBackToFrontAC(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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