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
        paint = getDarkerPaint(paint);
    }

    double start = arc.getAngleStart();
    double extent = arc.getAngleExtent();

    g2.setStroke(outlineStroke);

    if (extent < 0.0) {
        // CLOCKWISE charts
        handleClockwiseChart(g2, plotArea, arc, front, back, paint, outlinePaint, 
                           start, extent, drawFront, drawBack);
    } else if (extent > 0.0) {
        // ANTICLOCKWISE charts
        handleAnticlockwiseChart(g2, plotArea, arc, front, back, paint, outlinePaint, 
                               start, extent, drawFront, drawBack);
    }
}

private Paint getDarkerPaint(Paint paint) {
    if (paint instanceof Color) {
        Color c = (Color) paint;
        return c.darker();
    }
    return paint;
}

private void handleClockwiseChart(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                 Area front, Area back, Paint paint, Paint outlinePaint,
                                 double start, double extent, boolean drawFront, boolean drawBack) {
    
    double end = start + extent;
    
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            handleClockwiseFrontToFront(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                      extent, drawFront, drawBack);
        } else {
            handleClockwiseFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                     drawFront, drawBack);
        }
    } else {
        if (!isAngleAtFront(end)) {
            handleClockwiseBackToBack(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                   extent, drawFront, drawBack);
        } else {
            handleClockwiseBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                     drawFront, drawBack);
        }
    }
}

private void handleAnticlockwiseChart(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                     Area front, Area back, Paint paint, Paint outlinePaint,
                                     double start, double extent, boolean drawFront, boolean drawBack) {
    
    double end = start + extent;
    
    if (isAngleAtFront(start)) {
        if (!isAngleAtBack(end)) {
            handleAnticlockwiseFrontToFront(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                           extent, drawFront, drawBack);
        } else {
            handleAnticlockwiseFrontToBack(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                         drawFront, drawBack);
        }
    } else {
        if (!isAngleAtFront(end)) {
            handleAnticlockwiseBackToBack(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                        extent, drawFront, drawBack);
        } else {
            handleAnticlockwiseBackToFront(g2, plotArea, arc, front, back, paint, outlinePaint, 
                                         drawFront, drawBack);
        }
    }
}

private void handleClockwiseFrontToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                        Area front, Area back, Paint paint, Paint outlinePaint,
                                        double extent, boolean drawFront, boolean drawBack) {
    if (extent > -180.0) {
        // The segment is entirely at the front of the chart
        if (drawFront) {
            Area side = createRectangleArea(arc.getEndPoint().getX(), plotArea.getY(),
                                           arc.getStartPoint().getX() - arc.getEndPoint().getX(),
                                           plotArea.getHeight());
            side.intersect(front);
            fillAndDraw(g2, side, paint, outlinePaint);
        }
    } else {
        // The segment starts at the front, and wraps all the way around
        // the back and finishes at the front again
        Area side1 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getStartPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
        side1.intersect(front);

        Area side2 = createRectangleArea(arc.getEndPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getEndPoint().getX(),
                                       plotArea.getHeight());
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

private void handleClockwiseFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                       Area front, Area back, Paint paint, Paint outlinePaint,
                                       boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area side2 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getEndPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
        side2.intersect(back);
        fillAndDraw(g2, side2, paint, outlinePaint);
    }

    if (drawFront) {
        Area side1 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getStartPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
        side1.intersect(front);
        fillAndDraw(g2, side1, paint, outlinePaint);
    }
}

private void handleClockwiseBackToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                      Area front, Area back, Paint paint, Paint outlinePaint,
                                      double extent, boolean drawFront, boolean drawBack) {
    if (extent > -180.0) {
        // Whole segment stays at the back
        if (drawBack) {
            Area side = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                           arc.getEndPoint().getX() - arc.getStartPoint().getX(),
                                           plotArea.getHeight());
            side.intersect(back);
            fillAndDraw(g2, side, paint, outlinePaint);
        }
    } else {
        // Starts at the back, wraps around front, and finishes at back again
        Area side1 = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getStartPoint().getX(),
                                       plotArea.getHeight());
        side1.intersect(back);

        Area side2 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getEndPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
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

private void handleClockwiseBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                       Area front, Area back, Paint paint, Paint outlinePaint,
                                       boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area side1 = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getStartPoint().getX(),
                                       plotArea.getHeight());
        side1.intersect(back);
        fillAndDraw(g2, side1, paint, outlinePaint);
    }

    if (drawFront) {
        Area side2 = createRectangleArea(arc.getEndPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getEndPoint().getX(),
                                       plotArea.getHeight());
        side2.intersect(front);
        fillAndDraw(g2, side2, paint, outlinePaint);
    }
}

private void handleAnticlockwiseFrontToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                           Area front, Area back, Paint paint, Paint outlinePaint,
                                           double extent, boolean drawFront, boolean drawBack) {
    if (extent < 180.0) {
        // Segment only occupies the front
        if (drawFront) {
            Area side = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                           arc.getEndPoint().getX() - arc.getStartPoint().getX(),
                                           plotArea.getHeight());
            side.intersect(front);
            fillAndDraw(g2, side, paint, outlinePaint);
        }
    } else {
        // Segments wraps right around the back...
        Area side1 = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getStartPoint().getX(),
                                       plotArea.getHeight());
        side1.intersect(front);

        Area side2 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getEndPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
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

private void handleAnticlockwiseFrontToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                          Area front, Area back, Paint paint, Paint outlinePaint,
                                          boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area side2 = createRectangleArea(arc.getEndPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getEndPoint().getX(),
                                       plotArea.getHeight());
        side2.intersect(back);
        fillAndDraw(g2, side2, paint, outlinePaint);
    }

    if (drawFront) {
        Area side1 = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getStartPoint().getX(),
                                       plotArea.getHeight());
        side1.intersect(front);
        fillAndDraw(g2, side1, paint, outlinePaint);
    }
}

private void handleAnticlockwiseBackToBack(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                         Area front, Area back, Paint paint, Paint outlinePaint,
                                         double extent, boolean drawFront, boolean drawBack) {
    if (extent < 180.0) {
        // And finishes at back
        if (drawBack) {
            Area side = createRectangleArea(arc.getEndPoint().getX(), plotArea.getY(),
                                           arc.getStartPoint().getX() - arc.getEndPoint().getX(),
                                           plotArea.getHeight());
            side.intersect(back);
            fillAndDraw(g2, side, paint, outlinePaint);
        }
    } else {
        // Starts at back and wraps right around to the back again
        Area side1 = createRectangleArea(arc.getStartPoint().getX(), plotArea.getY(),
                                       plotArea.getX() - arc.getStartPoint().getX(),
                                       plotArea.getHeight());
        side1.intersect(back);

        Area side2 = createRectangleArea(arc.getEndPoint().getX(), plotArea.getY(),
                                       plotArea.getMaxX() - arc.getEndPoint().getX(),
                                       plotArea.getHeight());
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

private void handleAnticlockwiseBackToFront(Graphics2D g2, Rectangle2D plotArea, Arc2D arc,
                                           Area front, Area back, Paint paint, Paint outlinePaint,
                                           boolean drawFront, boolean drawBack) {
    if (drawBack) {
        Area side1 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getStartPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
        side1.intersect(back);
        fillAndDraw(g2, side1, paint, outlinePaint);
    }

    if (drawFront) {
        Area side2 = createRectangleArea(plotArea.getX(), plotArea.getY(),
                                       arc.getEndPoint().getX() - plotArea.getX(),
                                       plotArea.getHeight());
        side2.intersect(front);
        fillAndDraw(g2, side2, paint, outlinePaint);
    }
}

private Area createRectangleArea(double x, double y, double width, double height) {
    return new Area(new Rectangle2D.Double(x, y, width, height));
}

private void fillAndDraw(Graphics2D g2, Area area, Paint paint, Paint outlinePaint) {
    g2.setPaint(paint);
    g2.fill(area);
    g2.setPaint(outlinePaint);
    g2.draw(area);
}