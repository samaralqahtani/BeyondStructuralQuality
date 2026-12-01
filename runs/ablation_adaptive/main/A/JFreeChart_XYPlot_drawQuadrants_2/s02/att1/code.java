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

    double[] bounds = getBounds(xAxis, yAxis, area);
    Rectangle2D[] quadrants = getQuadrants(bounds, xx, yy);

    drawQuadrants(g2, quadrants);
}

private double[] getBounds(ValueAxis xAxis, ValueAxis yAxis, Rectangle2D area) {
    return new double[]{
            xAxis.valueToJava2D(xAxis.getLowerBound(), area, getDomainAxisEdge()),
            xAxis.valueToJava2D(xAxis.getUpperBound(), area, getDomainAxisEdge()),
            yAxis.valueToJava2D(yAxis.getLowerBound(), area, getRangeAxisEdge()),
            yAxis.valueToJava2D(yAxis.getUpperBound(), area, getRangeAxisEdge())
    };
}

private Rectangle2D[] getQuadrants(double[] bounds, double xx, double yy) {
    Rectangle2D[] quadrants = new Rectangle2D[4];
    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            quadrants[i] = getQuadrant(i, bounds, xx, yy);
        }
    }
    return quadrants;
}

private Rectangle2D getQuadrant(int index, double[] bounds, double xx, double yy) {
    double x = index % 2 == 0 ? bounds[0] : xx;
    double y = index < 2 ? bounds[3] : yy;
    double width = Math.abs(xx - bounds[index % 2]);
    double height = Math.abs(yy - bounds[2 + index / 2]);

    if (this.orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(y, yy), Math.min(x, xx), height, width);
    } else {
        return new Rectangle2D.Double(Math.min(x, xx), Math.min(y, yy), width, height);
    }
}

private void drawQuadrants(Graphics2D g2, Rectangle2D[] quadrants) {
    boolean somethingToDraw = Arrays.stream(quadrants).anyMatch(Objects::nonNull);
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