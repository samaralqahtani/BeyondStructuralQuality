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

    boolean somethingToDraw = false;
    Rectangle2D[] r = new Rectangle2D[4];
    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            r[i] = calculateRectangle(i, xx, yy, xxmin, xxmax, yymin, yymax, xmin, xmax, ymin, ymax);
            if (r[i] != null) {
                somethingToDraw = true;
            }
        }
    }

    if (somethingToDraw) {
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
}

private Rectangle2D calculateRectangle(int quadrant, double xx, double yy, double xxmin, double xxmax, double yymin, double yymax, double xmin, double xmax, double ymin, double ymax) {
    if ((quadrant == 0 && xx > xxmin && yy < yymax) || (quadrant == 2 && xx > xxmin && yy > yymin) || (quadrant == 1 && xx < xxmax && yy < yymax) || (quadrant == 3 && xx < xxmax && yy > yymin)) {
        if (this.orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(Math.min(yymin, yy), Math.min(xxmin, xx), Math.abs(yy - yymin), Math.abs(xx - xxmin));
        } else {
            return new Rectangle2D.Double(Math.min(xxmin, xx), Math.min(yymin, yy), Math.abs(xx - xxmin), Math.abs(yy - yymin));
        }
    }
    return null;
}