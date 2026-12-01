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
        handleClockwiseCase(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, extent, end);
    } else if (extent > 0.0) {  // the pie sections are arranged ANTICLOCKWISE
        handleAntiClockwiseCase(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, start, extent, end);
    }
}

private void handleClockwiseCase(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                 Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack,
                                 double start, double extent, double end) {
    
    if (isAngleAtFront(start)) {  // start at front
        if (!isAngleAtBack(end)) {
            if (extent > -180.0) {  // the segment is entirely at the front of the chart
                drawEntirelyFrontSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront);
            } else {  // the segment starts at the front, and wraps all the way around the back and finishes at the front again
                drawWrappingSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {  // starts at the front, finishes at the back (going around the left side)
            drawFrontToBackSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else {  // the segment starts at the back (still extending CLOCKWISE)
        if (!isAngleAtFront(end)) {
            if (extent > -180.0) {  // whole segment stays at the back
                drawEntirelyBackSegment(g2, plotArea, arc, back, paint, outlinePaint, drawBack);
            } else {  // starts at the back, wraps around front, and finishes at back again
                drawWrappingSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {  // starts at back, finishes at front (CLOCKWISE)
            drawBackToFrontSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    }
}

private void handleAntiClockwiseCase(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                     Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack,
                                     double start, double extent, double end) {
    
    if (isAngleAtFront(start)) {  // segment starts at the front
        if (!isAngleAtBack(end)) {  // and finishes at the front
            if (extent < 180.0) {  // segment only occupies the front
                drawEntirelyFrontSegmentAnticlockwise(g2, plotArea, arc, front, paint, outlinePaint, drawFront);
            } else {  // segments wraps right around the back...
                drawWrappingSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {  // segments starts at front and finishes at back...
            drawFrontToBackSegmentAnticlockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else {  // segment starts at back
        if (!isAngleAtFront(end)) {
            if (extent < 180.0) {  // and finishes at back
                drawEntirelyBackSegmentAnticlockwise(g2, plotArea, arc, back, paint, outlinePaint, drawBack);
            } else {  // starts at back and wraps right around to the back again
                drawWrappingSegmentAnticlockwise(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront);
            }
        } else {  // starts at the back and finishes at the front (wrapping the left side)
            drawBackToFrontSegmentAnticlockwise(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    }
}

private void drawEntirelyFrontSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front,
                                      Paint paint, Paint outlinePaint, boolean drawFront) {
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
}

private void drawEntirelyBackSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area back,
                                     Paint paint, Paint outlinePaint, boolean drawBack) {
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
}

private void drawWrappingSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area firstArea, Area secondArea,
                                 Paint paint, Paint outlinePaint, boolean drawFirst, boolean drawSecond,
                                 boolean isFirstFront) {
    
    Area side1 = new Area(new Rectangle2D.Double(
            isFirstFront ? plotArea.getX() : arc.getStartPoint().getX(), 
            plotArea.getY(),
            isFirstFront ? arc.getStartPoint().getX() - plotArea.getX() : plotArea.getMaxX() - arc.getStartPoint().getX(),
            plotArea.getHeight()));
    side1.intersect(firstArea);

    Area side2 = new Area(new Rectangle2D.Double(
            isFirstFront ? arc.getEndPoint().getX() : plotArea.getX(), 
            plotArea.getY(),
            isFirstFront ? plotArea.getMaxX() - arc.getEndPoint().getX() : arc.getEndPoint().getX() - plotArea.getX(),
            plotArea.getHeight()));
    side2.intersect(firstArea);
    
    g2.setPaint(paint);
    if (drawFirst) {
        g2.fill(side1);
        g2.fill(side2);
    }

    if (drawSecond) {
        g2.fill(secondArea);
    }

    g2.setPaint(outlinePaint);
    if (drawFirst) {
        g2.draw(side1);
        g2.draw(side2);
    }

    if (drawSecond) {
        g2.draw(secondArea);
    }
}

private void drawFrontToBackSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                    Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    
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

private void drawBackToFrontSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                    Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    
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

private void drawEntirelyFrontSegmentAnticlockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front,
                                                   Paint paint, Paint outlinePaint, boolean drawFront) {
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
}

private void drawEntirelyBackSegmentAnticlockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area back,
                                                  Paint paint, Paint outlinePaint, boolean drawBack) {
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
}

private void drawWrappingSegmentAnticlockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area firstArea, Area secondArea,
                                              Paint paint, Paint outlinePaint, boolean drawFirst, boolean drawSecond) {
    
    Area side1 = new Area(new Rectangle2D.Double(
            arc.getStartPoint().getX(), plotArea.getY(),
            plotArea.getX() - arc.getStartPoint().getX(),
            plotArea.getHeight()));
    side1.intersect(firstArea);

    Area side2 = new Area(new Rectangle2D.Double(
            arc.getEndPoint().getX(), plotArea.getY(),
            plotArea.getMaxX() - arc.getEndPoint().getX(),
            plotArea.getHeight()));
    side2.intersect(firstArea);

    g2.setPaint(paint);
    if (drawFirst) {
        g2.fill(side1);
        g2.fill(side2);
    }

    if (drawSecond) {
        g2.fill(secondArea);
    }

    g2.setPaint(outlinePaint);
    if (drawFirst) {
        g2.draw(side1);
        g2.draw(side2);
    }

    if (drawSecond) {
        g2.draw(secondArea);
    }
}

private void drawFrontToBackSegmentAnticlockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                                 Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    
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

private void drawBackToFrontSegmentAnticlockwise(Graphics2D g2, Rectangle2D plotArea, Arc2D arc, Area front, Area back,
                                                 Paint paint, Paint outlinePaint, boolean drawFront, boolean drawBack) {
    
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