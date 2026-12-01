protected void drawQuadrants(Graphics2D g2, Rectangle2D area)
{
    //  0 | 1
    //  --+--
    //  2 | 3
    ValueAxis xAxis = getDomainAxis();
    if (xAxis == null) {  // we can't draw quadrants without a valid x-axis
        return;
    }
    ValueAxis yAxis = getRangeAxis();
    if (yAxis == null) {  // we can't draw quadrants without a valid y-axis
        return;
    }

    // Calculate constrained origin point
    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    // Calculate axis bounds
    double xmin = xAxis.getLowerBound();
    double xmax = xAxis.getUpperBound();
    double ymin = yAxis.getLowerBound();
    double ymax = yAxis.getUpperBound();
    double xxmin = xAxis.valueToJava2D(xmin, area, getDomainAxisEdge());
    double xxmax = xAxis.valueToJava2D(xmax, area, getDomainAxisEdge());
    double yymin = yAxis.valueToJava2D(ymin, area, getRangeAxisEdge());
    double yymax = yAxis.valueToJava2D(ymax, area, getRangeAxisEdge());

    Rectangle2D[] rectangles = new Rectangle2D[4];
    boolean[] shouldDraw = new boolean[4];
    
    // Quadrant 0
    if (this.quadrantPaint[0] != null && x > xmin && y < ymax) {
        rectangles[0] = createQuadrantRectangle(xxmin, xx, yymax, yy);
        shouldDraw[0] = true;
    }
    
    // Quadrant 1
    if (this.quadrantPaint[1] != null && x < xmax && y < ymax) {
        rectangles[1] = createQuadrantRectangle(xx, xxmax, yymax, yy);
        shouldDraw[1] = true;
    }
    
    // Quadrant 2
    if (this.quadrantPaint[2] != null && x > xmin && y > ymin) {
        rectangles[2] = createQuadrantRectangle(xxmin, xx, yymin, yy);
        shouldDraw[2] = true;
    }
    
    // Quadrant 3
    if (this.quadrantPaint[3] != null && x < xmax && y > ymin) {
        rectangles[3] = createQuadrantRectangle(xx, xxmax, yymin, yy);
        shouldDraw[3] = true;
    }

    if (shouldDraw[0] || shouldDraw[1] || shouldDraw[2] || shouldDraw[3]) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                getBackgroundAlpha()));
        
        for (int i = 0; i < 4; i++) {
            if (this.quadrantPaint[i] != null && rectangles[i] != null) {
                g2.setPaint(this.quadrantPaint[i]);
                g2.fill(rectangles[i]);
            }
        }
        g2.setComposite(originalComposite);
    }
}

private Rectangle2D createQuadrantRectangle(double x1, double x2, double y1, double y2) {
    if (this.orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(y1, y2), Math.min(x1, x2),
                Math.abs(y2 - y1), Math.abs(x2 - x1));
    } else {  // PlotOrientation.VERTICAL
        return new Rectangle2D.Double(
                Math.min(x1, x2), Math.min(y1, y2),
                Math.abs(x2 - x1), Math.abs(y2 - y1));
    }
}