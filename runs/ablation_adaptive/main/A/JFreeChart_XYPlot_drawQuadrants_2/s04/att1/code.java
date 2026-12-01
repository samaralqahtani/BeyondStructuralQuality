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

    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();

    double xxmin = xAxis.valueToJava2D(xmin, area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xmax, area, getDomainAxisEdge());
    double yymin = yAxis.valueToJava2D(ymin, area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(ymax, area, getRangeAxisEdge());

    Rectangle2D[] r = new Rectangle2D[4];
    boolean somethingToDraw = drawQuadrant(r, 0, x > xmin && y < ymax, xxmin, yymax, xx, yy) ||
                              drawQuadrant(r, 1, x < xmax && y < ymax, xxmax, yymax, xx, yy) ||
                              drawQuadrant(r, 2, x > xmin && y > ymin, xxmin, yymin, xx, yy) ||
                              drawQuadrant(r, 3, x < xmax && y > ymin, xxmax, yymin, xx, yy);

    if (somethingToDraw) {
        drawOnGraphics(g2, r);
    }
}

private boolean drawQuadrant(Rectangle2D[] r, int index, boolean condition, double xxLimit, double yyLimit, double xx, double yy) {
    if (this.quadrantPaint[index] != null && condition) {
        r[index] = this.orientation == PlotOrientation.HORIZONTAL ?
                    new Rectangle2D.Double(Math.min(yyLimit, yy), Math.min(xxLimit, xx), Math.abs(yy - yyLimit), Math.abs(xx - xxLimit)) :
                    new Rectangle2D.Double(Math.min(xxLimit, xx), Math.min(yyLimit, yy), Math.abs(xx - xxLimit), Math.abs(yy - yyLimit));
        return true;
    }
    return false;
}

private void drawOnGraphics(Graphics2D g2, Rectangle2D[] r) {
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getBackgroundAlpha()));
    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null && r[i] != null) {
            g2.setPaint(this.quadrantPaint[i]);
            g2.fill(r[i]);
        }
    }
    g2.setComposite(originalComposite);
}