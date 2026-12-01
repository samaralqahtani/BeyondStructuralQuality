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

    double xmin = xAxis.getLowerBound();
    double xxmin = xAxis.valueToJava2D(xmin, area, getDomainAxisEdge());

    double xmax = xAxis.getUpperBound();
    double xxmax = xAxis.valueToJava2D(xmax, area, getDomainAxisEdge());

    double ymin = yAxis.getLowerBound();
    double yymin = yAxis.valueToJava2D(ymin, area, getRangeAxisEdge());

    double ymax = yAxis.getUpperBound();
    double yymax = yAxis.valueToJava2D(ymax, area, getRangeAxisEdge());

    Rectangle2D[] quadrants = createQuadrants(xx, yy, xxmin, xxmax, yymin, yymax);

    if (quadrants != null) {
        drawQuadrants(g2, quadrants);
    }
}

private Rectangle2D[] createQuadrants(double xx, double yy, double xxmin, double xxmax, double yymin, double yymax) {
    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            quadrants[i] = createQuadrant(i, xx, yy, xxmin, xxmax, yymin, yymax);
            somethingToDraw = quadrants[i] != null;
        }
    }

    return somethingToDraw ? quadrants : null;
}

private Rectangle2D createQuadrant(int index, double xx, double yy, double xxmin, double xxmax, double yymin, double yymax) {
    double x1 = index % 2 == 0 ? xxmin : xx;
    double x2 = index % 2 == 0 ? xx : xxmax;
    double y1 = index < 2 ? yymax : yy;
    double y2 = index < 2 ? yy : yymin;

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