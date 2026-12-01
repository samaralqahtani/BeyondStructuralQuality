protected void drawQuadrants(Graphics2D g2, Rectangle2D area)
{
    // Check for valid axes
    ValueAxis xAxis = getDomainAxis();
    if (xAxis == null) {
        return;
    }
    
    ValueAxis yAxis = getRangeAxis();
    if (yAxis == null) {
        return;
    }

    // Calculate constrained coordinates
    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());

    // Calculate axis bounds
    double xmin = xAxis.getLowerBound();
    double xxmin = xAxis.valueToJava2D(xmin, area, getDomainAxisEdge());
    double xmax = xAxis.getUpperBound();
    double xxmax = xAxis.valueToJava2D(xmax, area, getDomainAxisEdge());
    double ymin = yAxis.getLowerBound();
    double yymin = yAxis.valueToJava2D(ymin, area, getRangeAxisEdge());
    double ymax = yAxis.getUpperBound();
    double yymax = yAxis.valueToJava2D(ymax, area, getRangeAxisEdge());

    // Check if any quadrant needs to be drawn
    boolean somethingToDraw = false;
    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            somethingToDraw = true;
            break;
        }
    }
    
    if (!somethingToDraw) {
        return;
    }

    // Draw the quadrants
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
            getBackgroundAlpha()));
    
    Rectangle2D rect = null;
    
    // Quadrant 0
    if (this.quadrantPaint[0] != null && x > xmin && y < ymax) {
        if (this.orientation == PlotOrientation.HORIZONTAL) {
            rect = new Rectangle2D.Double(Math.min(yymax, yy),
                    Math.min(xxmin, xx), Math.abs(yy - yymax),
                    Math.abs(xx - xxmin));
        } else {  // PlotOrientation.VERTICAL
            rect = new Rectangle2D.Double(Math.min(xxmin, xx),
                    Math.min(yymax, yy), Math.abs(xx - xxmin),
                    Math.abs(yy - yymax));
        }
        g2.setPaint(this.quadrantPaint[0]);
        g2.fill(rect);
    }
    
    // Quadrant 1
    if (this.quadrantPaint[1] != null && x < xmax && y < ymax) {
        if (this.orientation == PlotOrientation.HORIZONTAL) {
            rect = new Rectangle2D.Double(Math.min(yymax, yy),
                    Math.min(xxmax, xx), Math.abs(yy - yymax),
                    Math.abs(xx - xxmax));
        } else {  // PlotOrientation.VERTICAL
            rect = new Rectangle2D.Double(Math.min(xx, xxmax),
                    Math.min(yymax, yy), Math.abs(xx - xxmax),
                    Math.abs(yy - yymax));
        }
        g2.setPaint(this.quadrantPaint[1]);
        g2.fill(rect);
    }
    
    // Quadrant 2
    if (this.quadrantPaint[2] != null && x > xmin && y > ymin) {
        if (this.orientation == PlotOrientation.HORIZONTAL) {
            rect = new Rectangle2D.Double(Math.min(yymin, yy),
                    Math.min(xxmin, xx), Math.abs(yy - yymin),
                    Math.abs(xx - xxmin));
        } else {  // PlotOrientation.VERTICAL
            rect = new Rectangle2D.Double(Math.min(xxmin, xx),
                    Math.min(yymin, yy), Math.abs(xx - xxmin),
                    Math.abs(yy - yymin));
        }
        g2.setPaint(this.quadrantPaint[2]);
        g2.fill(rect);
    }
    
    // Quadrant 3
    if (this.quadrantPaint[3] != null && x < xmax && y > ymin) {
        if (this.orientation == PlotOrientation.HORIZONTAL) {
            rect = new Rectangle2D.Double(Math.min(yymin, yy),
                    Math.min(xxmax, xx), Math.abs(yy - yymin),
                    Math.abs(xx - xxmax));
        } else {  // PlotOrientation.VERTICAL
            rect = new Rectangle2D.Double(Math.min(xx, xxmax),
                    Math.min(yymin, yy), Math.abs(xx - xxmax),
                    Math.abs(yy - yymin));
        }
        g2.setPaint(this.quadrantPaint[3]);
        g2.fill(rect);
    }
    
    g2.setComposite(originalComposite);
}