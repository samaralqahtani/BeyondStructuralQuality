protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();
    if (xAxis == null || yAxis == null) {
        return;
    }

    RectangleEdge xEdge = getDomainAxisEdge();
    RectangleEdge yEdge = getRangeAxisEdge();

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double xx = xAxis.valueToJava2D(x, area, xEdge);
    double yy = yAxis.valueToJava2D(y, area, yEdge);

    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();

    double[] xBounds = {xmin, xmax};
    double[] yBounds = {ymax, ymin};
    double[] xxBounds = {
        xAxis.valueToJava2D(xmin, area, xEdge),
        xAxis.valueToJava2D(xmax, area, xEdge)
    };
    double[] yyBounds = {
        yAxis.valueToJava2D(ymax, area, yEdge),
        yAxis.valueToJava2D(ymin, area, yEdge)
    };

    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < quadrants.length; i++) {
        int xIndex = i % 2;
        int yIndex = i / 2;

        boolean withinX = xIndex == 0
                ? x > xBounds[xIndex] : x < xBounds[xIndex];
        boolean withinY = yIndex == 0
                ? y < yBounds[yIndex] : y > yBounds[yIndex];

        if (this.quadrantPaint[i] != null && withinX && withinY) {
            quadrants[i] = createQuadrantRectangle(
                    xx, yy, xxBounds[xIndex], yyBounds[yIndex]);
            somethingToDraw = true;
        }
    }

    if (somethingToDraw) {
        fillQuadrants(g2, quadrants);
    }
}

private Rectangle2D createQuadrantRectangle(double xx, double yy,
                                             double xxBound,
                                             double yyBound) {
    double x1 = xx;
    double x2 = xxBound;
    double y1 = yy;
    double y2 = yyBound;

    if (this.orientation == PlotOrientation.HORIZONTAL) {
        x1 = yy;
        x2 = yyBound;
        y1 = xx;
        y2 = xxBound;
    }

    return new Rectangle2D.Double(
            Math.min(x1, x2), Math.min(y1, y2),
            Math.abs(x1 - x2), Math.abs(y1 - y2));
}

private void fillQuadrants(Graphics2D g2, Rectangle2D[] quadrants) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getBackgroundAlpha()));

    for (int i = 0; i < quadrants.length; i++) {
        if (quadrants[i] != null) {
            g2.setPaint(this.quadrantPaint[i]);
            g2.fill(quadrants[i]);
        }
    }

    g2.setComposite(originalComposite);
}