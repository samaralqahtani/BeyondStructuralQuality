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

    Rectangle2D[] r = new Rectangle2D[4];
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            r[i] = calculateQuadrantRectangle(i, xx, yy, xxmin, xxmax, yymin, yymax);
            if (r[i] != null) {
                somethingToDraw = true;
            }
        }
    }

    if (somethingToDraw) {
        drawQuadrants(g2, r);
    }
}

private Rectangle2D calculateQuadrantRectangle(int quadrant, double xx, double yy, double xxmin, double xxmax, double yymin, double yymax) {
    if ((quadrant == 0 || quadrant == 2) && xx <= xxmin) {
        return null;
    }
    if ((quadrant == 1 || quadrant == 3) && xx >= xxmax) {
        return null;
    }
    if ((quadrant == 0 || quadrant == 1) && yy >= yymax) {
        return null;
    }
    if ((quadrant == 2 || quadrant == 3) && yy <= yymin) {
        return null;
    }

    double x = (quadrant == 0 || quadrant == 2) ? xxmin : xx;
    double y = (quadrant == 0 || quadrant == 1) ? yymax : yy;
    double w = (quadrant == 0 || quadrant == 2) ? Math.abs(xx - xxmin) : Math.abs(xx - xxmax);
    double h = (quadrant == 0 || quadrant == 1) ? Math.abs(yy - yymax) : Math.abs(yy - yymin);

    return (this.orientation == PlotOrientation.HORIZONTAL) ? new Rectangle2D.Double(Math.min(yy, y), Math.min(xx, x), Math.abs(yy - y), w) : new Rectangle2D.Double(Math.min(xx, x), Math.min(yy, y), w, Math.abs(yy - y));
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