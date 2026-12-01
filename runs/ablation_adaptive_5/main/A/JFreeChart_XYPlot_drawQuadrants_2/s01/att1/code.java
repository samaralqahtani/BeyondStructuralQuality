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

    Rectangle2D[] rectangles = new Rectangle2D[4];
    boolean hasVisibleQuadrant = false;

    for (int quadrant = 0; quadrant < rectangles.length; quadrant++) {
        if (this.quadrantPaint[quadrant] == null
                || !isQuadrantVisible(quadrant, x, y, xmin, xmax, ymin, ymax)) {
            continue;
        }

        boolean leftQuadrant = quadrant % 2 == 0;
        boolean upperQuadrant = quadrant < 2;

        double xBoundary = leftQuadrant ? xxmin : xxmax;
        double yBoundary = upperQuadrant ? yymax : yymin;

        rectangles[quadrant] = createQuadrantRectangle(
                xx, yy, xBoundary, yBoundary);
        hasVisibleQuadrant = true;
    }

    if (hasVisibleQuadrant) {
        fillQuadrants(g2, rectangles);
    }
}

private boolean isQuadrantVisible(int quadrant, double x, double y,
        double xmin, double xmax, double ymin, double ymax) {
    boolean hasWidth = quadrant % 2 == 0 ? x > xmin : x < xmax;
    boolean hasHeight = quadrant < 2 ? y < ymax : y > ymin;
    return hasWidth && hasHeight;
}

private Rectangle2D createQuadrantRectangle(double x, double y,
        double xBoundary, double yBoundary) {
    double xStart = Math.min(x, xBoundary);
    double yStart = Math.min(y, yBoundary);
    double width = Math.abs(x - xBoundary);
    double height = Math.abs(y - yBoundary);

    if (this.orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(yStart, xStart, height, width);
    }
    return new Rectangle2D.Double(xStart, yStart, width, height);
}

private void fillQuadrants(Graphics2D g2, Rectangle2D[] rectangles) {
    Composite originalComposite = g2.getComposite();
    try {
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, getBackgroundAlpha()));

        for (int quadrant = 0; quadrant < rectangles.length; quadrant++) {
            if (rectangles[quadrant] != null) {
                g2.setPaint(this.quadrantPaint[quadrant]);
                g2.fill(rectangles[quadrant]);
            }
        }
    } finally {
        g2.setComposite(originalComposite);
    }
}