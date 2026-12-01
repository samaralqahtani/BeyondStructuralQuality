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
        handleClockwiseCase(g2, plotArea, arc, front, back, paint, outlinePaint, 
                           start, extent, end, drawFront, drawBack);
    } else if (extent > 0.0) {
        handleAntiClockwiseCase(g2, plotArea, arc, front, back, paint, outlinePaint, 
                               start, extent, end, drawFront, drawBack);
    }
}

private void handleClockwiseCase(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                 Area front, Area back, Paint paint, Paint outlinePaint,
                                 double start, double extent, double end,
                                 boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {  // start at front
        if (!isAngleAtBack(end)) {
            if (extent > -180.0) {
                drawEntirelyFrontSegment(g2, plotArea, arc, front, paint, outlinePaint, drawFront);
            } else {
                drawWrappingSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawFrontToBackSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else {  // starts at back
        if (!isAngleAtFront(end)) {
            if (extent > -180.0) {
                drawEntirelyBackSegment(g2, plotArea, arc, back, paint, outlinePaint, drawBack);
            } else {
                drawWrappingSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawBackToFrontSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    }
}

private void handleAntiClockwiseCase(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                     Area front, Area back, Paint paint, Paint outlinePaint,
                                     double start, double extent, double end,
                                     boolean drawFront, boolean drawBack) {
    
    if (isAngleAtFront(start)) {  // segment starts at the front
        if (!isAngleAtBack(end)) {  // and finishes at the front
            if (extent < 180.0) {
                drawEntirelyFrontSegmentAnti(g2, plotArea, arc, front, paint, outlinePaint, drawFront);
            } else {
                drawWrappingSegment(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack, true);
            }
        } else {
            drawFrontToBackSegmentAnti(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    } else {  // segment starts at back
        if (!isAngleAtFront(end)) {  // and finishes at back
            if (extent < 180.0) {
                drawEntirelyBackSegmentAnti(g2, plotArea, arc, back, paint, outlinePaint, drawBack);
            } else {
                drawWrappingSegment(g2, plotArea, arc, back, front, paint, outlinePaint, drawBack, drawFront, false);
            }
        } else {
            drawBackToFrontSegmentAnti(g2, plotArea, arc, front, back, paint, outlinePaint, drawFront, drawBack);
        }
    }
}

private void drawEntirelyFrontSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                      Area front, Paint paint, Paint outlinePaint, boolean drawFront) {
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

private void drawEntirelyBackSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                     Area back, Paint paint, Paint outlinePaint, boolean drawBack) {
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

private void drawWrappingSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                 Area firstArea, Area secondArea, Paint paint, Paint outlinePaint,
                                 boolean drawFirst, boolean drawSecond, boolean clockwise,
                                 boolean drawFront, boolean drawBack) {
    
    Area side1, side2;
    if (clockwise) {
        side1 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getStartPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side1.intersect(firstArea);
        
        side2 = new Area(new Rectangle2D.Double(
                arc.getEndPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getEndPoint().getX(),
                plotArea.getHeight()));
        side2.intersect(firstArea);
    } else {
        side1 = new Area(new Rectangle2D.Double(
                arc.getStartPoint().getX(), plotArea.getY(),
                plotArea.getMaxX() - arc.getStartPoint().getX(),
                plotArea.getHeight()));
        side1.intersect(firstArea);
        
        side2 = new Area(new Rectangle2D.Double(
                plotArea.getX(), plotArea.getY(),
                arc.getEndPoint().getX() - plotArea.getX(),
                plotArea.getHeight()));
        side2.intersect(firstArea);
    }
    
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

private void drawFrontToBackSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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

private void drawBackToFrontSegment(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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

private void drawEntirelyFrontSegmentAnti(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                          Area front, Paint paint, Paint outlinePaint, boolean drawFront) {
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

private void drawEntirelyBackSegmentAnti(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                          Area back, Paint paint, Paint outlinePaint, boolean drawBack) {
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

private void drawFrontToBackSegmentAnti(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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

private void drawBackToFrontSegmentAnti(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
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