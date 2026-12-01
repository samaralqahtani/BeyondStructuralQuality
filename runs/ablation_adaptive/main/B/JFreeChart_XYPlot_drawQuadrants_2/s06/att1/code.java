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

    double xxmin = xAxis.valueToJava2D(xAxis.getLowerBound(), area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xAxis.getUpperBound(), area, getDomainAxisEdge());

    double yymin = yAxis.valueToJava2D(yAxis.getLowerBound(), area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(yAxis.getUpperBound(), area, getRangeAxisEdge());

    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            quadrants[i] = createQuadrant(i, xx, yy, xxmin, xxmax, yymin, yymax);
            if (quadrants[i] != null) {
                somethingToDraw = true;
            }
        }
    }

    if (somethingToDraw) {
        drawQuadrants(g2, quadrants);
    }
}

private Rectangle2D createQuadrant(int index, double xx, double yy, double xxmin, double xxmax, double yymin, double yymax) {
    if ((index == 0 && xx > xxmin && yy < yymax) || (index == 1 && xx < xxmax && yy < yymax)
            || (index == 2 && xx > xxmin && yy > yymin) || (index == 3 && xx < xxmax && yy > yymin)) {
        double x = index < 2 ? Math.min(xxmin, xx) : Math.min(xx, xxmax);
        double y = index % 2 == 0 ? Math.min(yymax, yy) : Math.min(yymin, yy);
        double w = Math.abs(xx - (index < 2 ? xxmin : xxmax));
        double h = Math.abs(yy - (index % 2 == 0 ? yymax : yymin));

        return this.orientation == PlotOrientation.HORIZONTAL ? new Rectangle2D.Double(y, x, h, w)
                : new Rectangle2D.Double(x, y, w, h);
    }
    return null;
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