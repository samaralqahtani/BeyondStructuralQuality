protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();
    if (xAxis == null || yAxis == null) {
        return; // Cannot draw quadrants without valid axes
    }

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    double xxmin = xAxis.valueToJava2D(xAxis.getLowerBound(), area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xAxis.getUpperBound(), area, getDomainAxisEdge());
    double yymin = yAxis.valueToJava2D(yAxis.getLowerBound(), area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(yAxis.getUpperBound(), area, getRangeAxisEdge());

    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean somethingToDraw = createQuadrantRectangles(quadrants, x, y, xx, yy, xxmin, xxmax, yymin, yymax);

    if (somethingToDraw) {
        drawQuadrantGraphics(g2, quadrants);
    }
}

private boolean createQuadrantRectangles(Rectangle2D[] quadrants, double x, double y, double xx, double yy,
                                         double xxmin, double xxmax, double yymin, double yymax) {
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            quadrants[i] = createQuadrantRectangle(i, x, y, xx, yy, xxmin, xxmax, yymin, yymax);
            if (quadrants[i] != null) {
                somethingToDraw = true;
            }
        }
    }

    return somethingToDraw;
}

private Rectangle2D createQuadrantRectangle(int quadrant, double x, double y, double xx, double yy,
                                            double xxmin, double xxmax, double yymin, double yymax) {
    switch (quadrant) {
        case 0:
            return (x > xxmin && y < yymax) ? createRectangle(xxmin, xx, yymax, yy, true) : null;
        case 1:
            return (x < xxmax && y < yymax) ? createRectangle(xx, xxmax, yymax, yy, true) : null;
        case 2:
            return (x > xxmin && y > yymin) ? createRectangle(xxmin, xx, yy, yymin, false) : null;
        case 3:
            return (x < xxmax && y > yymin) ? createRectangle(xx, xxmax, yy, yymin, false) : null;
        default:
            return null;
    }
}

private Rectangle2D createRectangle(double x1, double x2, double y1, double y2, boolean isUpper) {
    if (this.orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(y1, y2), Math.min(x1, x2), Math.abs(y1 - y2), Math.abs(x1 - x2));
    } else { // PlotOrientation.VERTICAL
        return new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x1 - x2), Math.abs(y1 - y2));
    }
}

private void drawQuadrantGraphics(Graphics2D g2, Rectangle2D[] quadrants) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getBackgroundAlpha()));

    for (int i = 0; i < quadrants.length; i++) {
        if (this.quadrantPaint[i] != null && quadrants[i] != null) {
            g2.setPaint(this.quadrantPaint[i]);
            g2.fill(quadrants[i]);
        }
    }

    g2.setComposite(originalComposite);
}