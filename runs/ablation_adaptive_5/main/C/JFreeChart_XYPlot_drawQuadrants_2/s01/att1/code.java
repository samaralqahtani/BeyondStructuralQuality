protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();
    if (xAxis == null || yAxis == null) {
        return;
    }

    RectangleEdge domainEdge = getDomainAxisEdge();
    RectangleEdge rangeEdge = getRangeAxisEdge();

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();

    double xx = xAxis.valueToJava2D(x, area, domainEdge);
    double yy = yAxis.valueToJava2D(y, area, rangeEdge);
    double xxmin = xAxis.valueToJava2D(xmin, area, domainEdge);
    double xxmax = xAxis.valueToJava2D(xmax, area, domainEdge);
    double yymin = yAxis.valueToJava2D(ymin, area, rangeEdge);
    double yymax = yAxis.valueToJava2D(ymax, area, rangeEdge);

    double[] xBounds = {xxmin, xxmax, xxmin, xxmax};
    double[] yBounds = {yymax, yymax, yymin, yymin};
    boolean[] hasWidth = {x > xmin, x < xmax, x > xmin, x < xmax};
    boolean[] hasHeight = {y < ymax, y < ymax, y > ymin, y > ymin};

    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < quadrants.length; i++) {
        if (this.quadrantPaint[i] != null
                && hasWidth[i] && hasHeight[i]) {
            quadrants[i] = createQuadrantRectangle(
                    xx, yy, xBounds[i], yBounds[i]);
            somethingToDraw = true;
        }
    }

    if (somethingToDraw) {
        fillQuadrants(g2, quadrants);
    }
}

private Rectangle2D createQuadrantRectangle(double x, double y,
                                             double xBound,
                                             double yBound) {
    double width = Math.abs(x - xBound);
    double height = Math.abs(y - yBound);

    if (this.orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(y, yBound), Math.min(x, xBound), height, width);
    }

    return new Rectangle2D.Double(
            Math.min(x, xBound), Math.min(y, yBound), width, height);
}

private void fillQuadrants(Graphics2D g2, Rectangle2D[] quadrants) {
    Composite originalComposite = g2.getComposite();
    try {
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getBackgroundAlpha()));
        for (int i = 0; i < quadrants.length; i++) {
            if (quadrants[i] != null) {
                g2.setPaint(this.quadrantPaint[i]);
                g2.fill(quadrants[i]);
            }
        }
    }
    finally {
        g2.setComposite(originalComposite);
    }
}