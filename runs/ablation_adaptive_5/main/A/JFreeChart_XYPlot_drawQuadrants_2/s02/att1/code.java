protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();
    if (xAxis == null || yAxis == null) {
        return;
    }

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());

    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();

    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());
    double xxmin = xAxis.valueToJava2D(xmin, area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xmax, area, getDomainAxisEdge());
    double yymin = yAxis.valueToJava2D(ymin, area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(ymax, area, getRangeAxisEdge());

    double[] xBoundaries = {xxmin, xxmax, xxmin, xxmax};
    double[] yBoundaries = {yymax, yymax, yymin, yymin};
    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean horizontal = this.orientation == PlotOrientation.HORIZONTAL;
    boolean somethingToDraw = false;

    for (int quadrant = 0; quadrant < quadrants.length; quadrant++) {
        if (this.quadrantPaint[quadrant] == null
                || !isInsideQuadrant(quadrant, x, y, xmin, xmax, ymin, ymax)) {
            continue;
        }

        quadrants[quadrant] = createQuadrantRectangle(
                xx, yy, xBoundaries[quadrant], yBoundaries[quadrant],
                horizontal);
        somethingToDraw = true;
    }

    if (!somethingToDraw) {
        return;
    }

    Composite originalComposite = g2.getComposite();
    try {
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getBackgroundAlpha()));

        for (int quadrant = 0; quadrant < quadrants.length; quadrant++) {
            if (quadrants[quadrant] != null) {
                g2.setPaint(this.quadrantPaint[quadrant]);
                g2.fill(quadrants[quadrant]);
            }
        }
    } finally {
        g2.setComposite(originalComposite);
    }
}

private boolean isInsideQuadrant(int quadrant, double x, double y,
        double xmin, double xmax, double ymin, double ymax) {
    boolean right = (quadrant & 1) != 0;
    boolean bottom = (quadrant & 2) != 0;

    boolean withinX = right ? x < xmax : x > xmin;
    boolean withinY = bottom ? y > ymin : y < ymax;
    return withinX && withinY;
}

private Rectangle2D createQuadrantRectangle(double xx, double yy,
        double xBoundary, double yBoundary, boolean horizontal) {
    double x1 = horizontal ? yy : xx;
    double x2 = horizontal ? yBoundary : xBoundary;
    double y1 = horizontal ? xx : yy;
    double y2 = horizontal ? xBoundary : yBoundary;

    return new Rectangle2D.Double(
            Math.min(x1, x2),
            Math.min(y1, y2),
            Math.abs(x2 - x1),
            Math.abs(y2 - y1));
}