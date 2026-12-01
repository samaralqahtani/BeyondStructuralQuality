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

    Rectangle2D[] quadrants = new Rectangle2D[4];
    boolean somethingToDraw = createQuadrants(quadrants, x, y, xx, yy, xxmin, xxmax, yymin, yymax);

    if (somethingToDraw) {
        drawQuadrantGraphics(g2, quadrants);
    }
}

private boolean createQuadrants(Rectangle2D[] quadrants, double x, double y, double xx, double yy,
                                 double xxmin, double xxmax, double yymin, double yymax) {
    boolean somethingToDraw = false;

    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            quadrants[i] = calculateQuadrantBounds(i, x, y, xx, yy, xxmin, xxmax, yymin, yymax);
            if (quadrants[i] != null) {
                somethingToDraw = true;
            }
        }
    }

    return somethingToDraw;
}

private Rectangle2D calculateQuadrantBounds(int quadrant, double x, double y, double xx, double yy,
                                            double xxmin, double xxmax, double yymin, double yymax) {
    boolean isHorizontal = this.orientation == PlotOrientation.HORIZONTAL;

    switch (quadrant) {
        case 0:
            if (x > xxmin && y < yymax) {
                return createRectangle(isHorizontal, yymax, yy, xxmin, xx);
            }
            break;
        case 1:
            if (x < xxmax && y < yymax) {
                return createRectangle(isHorizontal, yymax, yy, xx, xxmax);
            }
            break;
        case 2:
            if (x > xxmin && y > yymin) {
                return createRectangle(isHorizontal, yy, yymin, xxmin, xx);
            }
            break;
        case 3:
            if (x < xxmax && y > yymin) {
                return createRectangle(isHorizontal, yy, yymin, xx, xxmax);
            }
            break;
    }

    return null;
}

private Rectangle2D createRectangle(boolean isHorizontal, double y1, double y2, double x1, double x2) {
    if (isHorizontal) {
        return new Rectangle2D.Double(Math.min(y1, y2), Math.min(x1, x2),
                Math.abs(y2 - y1), Math.abs(x2 - x1));
    } else {
        return new Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2),
                Math.abs(x2 - x1), Math.abs(y2 - y1));
    }
}

private void drawQuadrantGraphics(Graphics2D g2, Rectangle2D[] quadrants) {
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