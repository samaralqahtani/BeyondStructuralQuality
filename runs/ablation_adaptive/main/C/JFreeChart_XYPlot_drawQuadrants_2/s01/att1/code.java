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

    Rectangle2D[] r = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            r[i] = calculateRectangle(i, xx, yy, xxmin, xxmax, yymax, yymin);
            somethingToDraw = somethingToDraw || r[i] != null;
        }
    }

    if (somethingToDraw) {
        drawQuadrants(g2, r);
    }
}

private Rectangle2D calculateRectangle(int quadrant, double xx, double yy, double xxmin, double xxmax, double yymax, double yymin) {
    switch (quadrant) {
        case 0:
            return (xx > xxmin && yy < yymax) ? createRectangle(xxmin, xx, yymax, yy) : null;
        case 1:
            return (xx < xxmax && yy < yymax) ? createRectangle(xx, xxmax, yymax, yy) : null;
        case 2:
            return (xx > xxmin && yy > yymin) ? createRectangle(xxmin, xx, yy, yymin) : null;
        case 3:
            return (xx < xxmax && yy > yymin) ? createRectangle(xx, xxmax, yy, yymin) : null;
        default:
            return null;
    }
}

private Rectangle2D createRectangle(double x1, double x2, double y1, double y2) {
    return this.orientation == PlotOrientation.HORIZONTAL
            ? new Rectangle2D.Double(Math.min(y1, y2), Math.min(x1, x2), Math.abs(y2 - y1), Math.abs(x2 - x1))
            : new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1), Math.abs(y2 - y1));
}

private void drawQuadrants(Graphics2D g2, Rectangle2D[] r) {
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