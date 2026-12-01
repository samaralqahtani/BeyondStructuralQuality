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

    double[] xxBounds = getBounds(xAxis, area, getDomainAxisEdge());
    double[] yyBounds = getBounds(yAxis, area, getRangeAxisEdge());

    boolean somethingToDraw = false;
    Rectangle2D[] r = new Rectangle2D[4];
    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            r[i] = getQuadrantArea(i, xx, yy, xxBounds, yyBounds);
            somethingToDraw = somethingToDraw || r[i] != null;
        }
    }

    if (somethingToDraw) {
        drawQuadrants(g2, r);
    }
}

private double[] getBounds(ValueAxis axis, Rectangle2D area, RectangleEdge edge) {
    double lowerBound = axis.valueToJava2D(axis.getLowerBound(), area, edge);
    double upperBound = axis.valueToJava2D(axis.getUpperBound(), area, edge);
    return new double[] {lowerBound, upperBound};
}

private Rectangle2D getQuadrantArea(int index, double xx, double yy, double[] xxBounds, double[] yyBounds) {
    boolean[] inBounds = {xx > xxBounds[0], xx < xxBounds[1], yy > yyBounds[0], yy < yyBounds[1]};
    int[] quadrantIndex = {0, 1, 2, 3};
    if (inBounds[quadrantIndex[index % 2]] && inBounds[quadrantIndex[(index / 2) + 2]]) {
        return this.orientation == PlotOrientation.HORIZONTAL
                ? new Rectangle2D.Double(Math.min(yyBounds[index / 2], yy), Math.min(xxBounds[index % 2], xx),
                Math.abs(yy - yyBounds[index / 2]), Math.abs(xx - xxBounds[index % 2]))
                : new Rectangle2D.Double(Math.min(xxBounds[index % 2], xx), Math.min(yyBounds[index / 2], yy),
                Math.abs(xx - xxBounds[index % 2]), Math.abs(yy - yyBounds[index / 2]));
    }
    return null;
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