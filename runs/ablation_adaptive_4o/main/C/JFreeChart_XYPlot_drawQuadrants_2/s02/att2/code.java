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

    double[] xBounds = calculateBounds(xAxis, area, getDomainAxisEdge());
    double[] yBounds = calculateBounds(yAxis, area, getRangeAxisEdge());

    Rectangle2D[] quadrants = createQuadrantRectangles(x, y, xx, yy, xBounds, yBounds);
    drawQuadrantRectangles(g2, quadrants);
}

private double[] calculateBounds(ValueAxis axis, Rectangle2D area, RectangleEdge edge) {
    double lowerBound = axis.getLowerBound();
    double upperBound = axis.getUpperBound();
    double lowerBoundJava2D = axis.valueToJava2D(lowerBound, area, edge);
    double upperBoundJava2D = axis.valueToJava2D(upperBound, area, edge);
    return new double[]{lowerBound, upperBound, lowerBoundJava2D, upperBoundJava2D};
}

private Rectangle2D[] createQuadrantRectangles(double x, double y, double xx, double yy, double[] xBounds, double[] yBounds) {
    Rectangle2D[] quadrants = new Rectangle2D[4];

    if (this.quadrantPaint[0] != null && x > xBounds[0] && y < yBounds[1]) {
        quadrants[0] = createRectangle(xx, yy, xBounds[2], yBounds[3], this.orientation, true, false);
    }
    if (this.quadrantPaint[1] != null && x < xBounds[1] && y < yBounds[1]) {
        quadrants[1] = createRectangle(xx, yy, xBounds[3], yBounds[3], this.orientation, false, false);
    }
    if (this.quadrantPaint[2] != null && x > xBounds[0] && y > yBounds[0]) {
        quadrants[2] = createRectangle(xx, yy, xBounds[2], yBounds[2], this.orientation, true, true);
    }
    if (this.quadrantPaint[3] != null && x < xBounds[1] && y > yBounds[0]) {
        quadrants[3] = createRectangle(xx, yy, xBounds[3], yBounds[2], this.orientation, false, true);
    }

    return quadrants;
}

private Rectangle2D createRectangle(double xx, double yy, double xBound, double yBound, PlotOrientation orientation, boolean isLeft, boolean isBottom) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(yBound, yy), Math.min(xBound, xx),
                Math.abs(yy - yBound), Math.abs(xx - xBound)
        );
    } else { // PlotOrientation.VERTICAL
        return new Rectangle2D.Double(
                Math.min(xBound, xx), Math.min(yBound, yy),
                Math.abs(xx - xBound), Math.abs(yy - yBound)
        );
    }
}

private void drawQuadrantRectangles(Graphics2D g2, Rectangle2D[] quadrants) {
    boolean somethingToDraw = false;
    for (int i = 0; i < quadrants.length; i++) {
        if (quadrants[i] != null) {
            somethingToDraw = true;
            break;
        }
    }

    if (somethingToDraw) {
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
}