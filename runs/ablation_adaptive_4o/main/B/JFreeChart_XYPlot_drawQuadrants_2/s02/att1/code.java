protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();

    if (xAxis == null || yAxis == null) {
        return; // Cannot draw quadrants without valid axes
    }

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    double xxmin = xAxis.valueToJava2D(xAxis.getLowerBound(), area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xAxis.getUpperBound(), area, getDomainAxisEdge());
    double yymin = yAxis.valueToJava2D(yAxis.getLowerBound(), area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(yAxis.getUpperBound(), area, getRangeAxisEdge());

    Rectangle2D[] quadrants = calculateQuadrantRectangles(x, y, xx, yy, xxmin, xxmax, yymin, yymax);
    drawQuadrantGraphics(g2, quadrants);
}

private Rectangle2D[] calculateQuadrantRectangles(double x, double y, double xx, double yy,
                                                  double xxmin, double xxmax, double yymin, double yymax) {
    Rectangle2D[] quadrants = new Rectangle2D[4];

    if (this.quadrantPaint[0] != null && x > getDomainAxis().getLowerBound() && y < getRangeAxis().getUpperBound()) {
        quadrants[0] = createQuadrantRectangle(xxmin, xx, yymax, yy, PlotOrientation.VERTICAL);
    }
    if (this.quadrantPaint[1] != null && x < getDomainAxis().getUpperBound() && y < getRangeAxis().getUpperBound()) {
        quadrants[1] = createQuadrantRectangle(xx, xxmax, yymax, yy, PlotOrientation.VERTICAL);
    }
    if (this.quadrantPaint[2] != null && x > getDomainAxis().getLowerBound() && y > getRangeAxis().getLowerBound()) {
        quadrants[2] = createQuadrantRectangle(xxmin, xx, yy, yymin, PlotOrientation.VERTICAL);
    }
    if (this.quadrantPaint[3] != null && x < getDomainAxis().getUpperBound() && y > getRangeAxis().getLowerBound()) {
        quadrants[3] = createQuadrantRectangle(xx, xxmax, yy, yymin, PlotOrientation.VERTICAL);
    }

    return quadrants;
}

private Rectangle2D createQuadrantRectangle(double x1, double x2, double y1, double y2, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(y1, y2), Math.min(x1, x2), Math.abs(y2 - y1), Math.abs(x2 - x1));
    } else {
        return new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1), Math.abs(y2 - y1));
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