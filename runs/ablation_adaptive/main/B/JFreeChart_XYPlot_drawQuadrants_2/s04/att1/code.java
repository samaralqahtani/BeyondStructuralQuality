protected void drawQuadrants(Graphics2D g2, Rectangle2D area) {
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();

    if (xAxis == null || yAxis == null) {
        return;
    }

    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());

    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    double[] xBounds = getAxisBounds(xAxis, area, getDomainAxisEdge());
    double[] yBounds = getAxisBounds(yAxis, area, getRangeAxisEdge());

    Rectangle2D[] quadrants = createQuadrants(x, y, xBounds, yBounds, yy, xx);

    if (hasQuadrantsToDraw(quadrants)) {
        drawQuadrants(g2, quadrants);
    }
}

private double[] getAxisBounds(ValueAxis axis, Rectangle2D area, RectangleEdge edge) {
    double lowerBound = axis.getLowerBound();
    double upperBound = axis.getUpperBound();

    return new double[] {
        axis.valueToJava2D(lowerBound, area, edge),
        axis.valueToJava2D(upperBound, area, edge)
    };
}

private Rectangle2D[] createQuadrants(double x, double y, double[] xBounds, double[] yBounds, double yy, double xx) {
    Rectangle2D[] quadrants = new Rectangle2D[4];

    if (this.quadrantPaint[0] != null && x > xBounds[0] && y < yBounds[1]) {
        quadrants[0] = createQuadrantRectangle(yBounds[1], xBounds[0], yy, xx);
    }
    if (this.quadrantPaint[1] != null && x < xBounds[1] && y < yBounds[1]) {
        quadrants[1] = createQuadrantRectangle(yBounds[1], xBounds[1], yy, xx);
    }
    if (this.quadrantPaint[2] != null && x > xBounds[0] && y > yBounds[0]) {
        quadrants[2] = createQuadrantRectangle(yBounds[0], xBounds[0], yy, xx);
    }
    if (this.quadrantPaint[3] != null && x < xBounds[1] && y > yBounds[0]) {
        quadrants[3] = createQuadrantRectangle(yBounds[0], xBounds[1], yy, xx);
    }

    return quadrants;
}

private Rectangle2D createQuadrantRectangle(double yBound, double xBound, double yy, double xx) {
    return this.orientation == PlotOrientation.HORIZONTAL
        ? new Rectangle2D.Double(Math.min(yBound, yy), Math.min(xBound, xx), Math.abs(yy - yBound), Math.abs(xx - xBound))
        : new Rectangle2D.Double(Math.min(xBound, xx), Math.min(yBound, yy), Math.abs(xx - xBound), Math.abs(yy - yBound));
}

private boolean hasQuadrantsToDraw(Rectangle2D[] quadrants) {
    for (Rectangle2D quadrant : quadrants) {
        if (quadrant != null) {
            return true;
        }
    }
    return false;
}

private void drawQuadrants(Graphics2D g2, Rectangle2D[] quadrants) {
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