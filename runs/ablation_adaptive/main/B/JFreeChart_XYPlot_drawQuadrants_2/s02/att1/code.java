protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();

    if (xAxis == null || yAxis == null) {
        return;
    }

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());

    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    double xxmin = getAxisValueToJava2D(xAxis, xAxis.getLowerBound(), area);
    double xxmax = getAxisValueToJava2D(xAxis, xAxis.getUpperBound(), area);
    double yymin = getAxisValueToJava2D(yAxis, yAxis.getLowerBound(), area);
    double yymax = getAxisValueToJava2D(yAxis, yAxis.getUpperBound(), area);

    Rectangle2D[] quadrants = createQuadrants(x, y, xmin, xmax, ymin, ymax, xx, yy, xxmin, xxmax, yymin, yymax);

    if (quadrants != null) {
        drawQuadrants(g2, quadrants);
    }
}

private double getAxisValueToJava2D(ValueAxis axis, double bound, Rectangle2D area) {
    return axis.valueToJava2D(bound, area, getDomainAxisEdge());
}

private Rectangle2D[] createQuadrants(double x, double y, double xmin, double xmax, double ymin, double ymax, double xx, double yy, double xxmin, double xxmax, double yymin, double yymax) {
    Rectangle2D[] quadrants = new Rectangle2D[4];

    if (this.quadrantPaint[0] != null && x > xmin && y < ymax) {
        quadrants[0] = createQuadrant(xxmin, xx, yymax, yy);
    }
    if (this.quadrantPaint[1] != null && x < xmax && y < ymax) {
        quadrants[1] = createQuadrant(xx, xxmax, yymax, yy);
    }
    if (this.quadrantPaint[2] != null && x > xmin && y > ymin) {
        quadrants[2] = createQuadrant(xxmin, xx, yy, yymin);
    }
    if (this.quadrantPaint[3] != null && x < xmax && y > ymin) {
        quadrants[3] = createQuadrant(xx, xxmax, yy, yymin);
    }

    for (Rectangle2D quadrant : quadrants) {
        if (quadrant != null) {
            return quadrants;
        }
    }

    return null;
}

private Rectangle2D createQuadrant(double x1, double x2, double y1, double y2) {
    return this.orientation == PlotOrientation.HORIZONTAL
            ? new Rectangle2D.Double(Math.min(y1, y2), Math.min(x1, x2), Math.abs(y2 - y1), Math.abs(x2 - x1))
            : new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1), Math.abs(y2 - y1));
}

private void drawQuadrants(Graphics2D g2, Rectangle2D[] quadrants) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getBackgroundAlpha()));

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null && quadrants[i] != null) {
            g2.setPaint(this.quadrantPaint[i]);
            g2.fill(quadrants[i]);
        }
    }

    g2.setComposite(originalComposite);
}