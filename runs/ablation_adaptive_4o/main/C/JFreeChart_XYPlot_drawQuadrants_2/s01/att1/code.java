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
    if (quadrants == null) {
        return;
    }

    drawQuadrantRectangles(g2, quadrants);
}

private Rectangle2D[] calculateQuadrantRectangles(double x, double y, double xx, double yy,
                                                  double xxmin, double xxmax, double yymin, double yymax) {
    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean isHorizontal = this.orientation == PlotOrientation.HORIZONTAL;

    if (this.quadrantPaint[0] != null && x > xxmin && y < yymax) {
        quadrants[0] = createRectangle(isHorizontal, yymax, yy, xxmin, xx, yymax - yy, xx - xxmin);
    }
    if (this.quadrantPaint[1] != null && x < xxmax && y < yymax) {
        quadrants[1] = createRectangle(isHorizontal, yymax, yy, xx, xxmax, yymax - yy, xxmax - xx);
    }
    if (this.quadrantPaint[2] != null && x > xxmin && y > yymin) {
        quadrants[2] = createRectangle(isHorizontal, yy, yymin, xxmin, xx, yy - yymin, xx - xxmin);
    }
    if (this.quadrantPaint[3] != null && x < xxmax && y > yymin) {
        quadrants[3] = createRectangle(isHorizontal, yy, yymin, xx, xxmax, yy - yymin, xxmax - xx);
    }

    return quadrants;
}

private Rectangle2D createRectangle(boolean isHorizontal, double y1, double y2, double x1, double x2,
                                    double height, double width) {
    if (isHorizontal) {
        return new Rectangle2D.Double(Math.min(y1, y2), Math.min(x1, x2), Math.abs(height), Math.abs(width));
    } else {
        return new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(width), Math.abs(height));
    }
}

private void drawQuadrantRectangles(Graphics2D g2, Rectangle2D[] quadrants) {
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