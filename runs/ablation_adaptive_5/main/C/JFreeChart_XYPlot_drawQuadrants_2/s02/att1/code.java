protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();
    if (xAxis == null || yAxis == null) {
        return;
    }

    RectangleEdge xAxisEdge = getDomainAxisEdge();
    RectangleEdge yAxisEdge = getRangeAxisEdge();

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());

    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();

    double xx = xAxis.valueToJava2D(x, area, xAxisEdge);
    double yy = yAxis.valueToJava2D(y, area, yAxisEdge);
    double xxmin = xAxis.valueToJava2D(xmin, area, xAxisEdge);
    double xxmax = xAxis.valueToJava2D(xmax, area, xAxisEdge);
    double yymin = yAxis.valueToJava2D(ymin, area, yAxisEdge);
    double yymax = yAxis.valueToJava2D(ymax, area, yAxisEdge);

    Rectangle2D[] rectangles = new Rectangle2D[4];
    rectangles[0] = createQuadrantRectangle(0, x > xmin && y < ymax,
            xxmin, xx, yymax, yy);
    rectangles[1] = createQuadrantRectangle(1, x < xmax && y < ymax,
            xx, xxmax, yymax, yy);
    rectangles[2] = createQuadrantRectangle(2, x > xmin && y > ymin,
            xxmin, xx, yy, yymin);
    rectangles[3] = createQuadrantRectangle(3, x < xmax && y > ymin,
            xx, xxmax, yy, yymin);

    if (hasDrawableQuadrant(rectangles)) {
        fillQuadrants(g2, rectangles);
    }
}

private Rectangle2D createQuadrantRectangle(int quadrant,
                                            boolean hasArea,
                                            double x1,
                                            double x2,
                                            double y1,
                                            double y2) {
    if (!hasArea || this.quadrantPaint[quadrant] == null) {
        return null;
    }

    if (this.orientation == PlotOrientation.HORIZONTAL) {
        return createRectangle(y1, y2, x1, x2);
    }
    return createRectangle(x1, x2, y1, y2);
}

private Rectangle2D createRectangle(double x1, double x2,
                                    double y1, double y2) {
    return new Rectangle2D.Double(
            Math.min(x1, x2),
            Math.min(y1, y2),
            Math.abs(x2 - x1),
            Math.abs(y2 - y1));
}

private boolean hasDrawableQuadrant(Rectangle2D[] rectangles) {
    for (int i = 0; i < rectangles.length; i++) {
        if (rectangles[i] != null) {
            return true;
        }
    }
    return false;
}

private void fillQuadrants(Graphics2D g2, Rectangle2D[] rectangles) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, getBackgroundAlpha()));
    try {
        for (int i = 0; i < rectangles.length; i++) {
            if (rectangles[i] != null) {
                g2.setPaint(this.quadrantPaint[i]);
                g2.fill(rectangles[i]);
            }
        }
    }
    finally {
        g2.setComposite(originalComposite);
    }
}