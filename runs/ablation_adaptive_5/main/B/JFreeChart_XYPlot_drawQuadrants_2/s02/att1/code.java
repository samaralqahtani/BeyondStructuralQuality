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

    double[] xBounds = {
        xAxis.valueToJava2D(xmin, area, getDomainAxisEdge()),
        xAxis.valueToJava2D(xmax, area, getDomainAxisEdge())
    };
    double[] yBounds = {
        yAxis.valueToJava2D(ymax, area, getRangeAxisEdge()),
        yAxis.valueToJava2D(ymin, area, getRangeAxisEdge())
    };

    boolean[] xAvailable = {x > xmin, x < xmax};
    boolean[] yAvailable = {y < ymax, y > ymin};

    Rectangle2D[] quadrants = new Rectangle2D[4];
    int quadrantCount = 0;

    for (int i = 0; i < quadrants.length; i++) {
        int xIndex = i % 2;
        int yIndex = i / 2;
        if (this.quadrantPaint[i] != null
                && xAvailable[xIndex] && yAvailable[yIndex]) {
            quadrants[i] = createQuadrantRectangle(
                    xx, yy, xBounds[xIndex], yBounds[yIndex]);
            quadrantCount++;
        }
    }

    if (quadrantCount > 0) {
        fillQuadrants(g2, quadrants);
    }
}

private Rectangle2D createQuadrantRectangle(double x, double y,
                                             double xBound, double yBound) {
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