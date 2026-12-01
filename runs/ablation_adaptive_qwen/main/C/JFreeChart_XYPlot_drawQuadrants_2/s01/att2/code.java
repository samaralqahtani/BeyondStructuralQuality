protected void drawQuadrants(Graphics2D g2, Rectangle2D area)
{
    //  0 | 1
    //  --+--
    //  2 | 3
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
    
    Rectangle2D[] r = new Rectangle2D[] {null, null, null, null};
    boolean somethingToDraw = false;
    
    if (this.quadrantPaint[0] != null) {
        if (x > xAxis.getLowerBound() && y < yAxis.getUpperBound()) {
            if (this.orientation == PlotOrientation.HORIZONTAL) {
                r[0] = new Rectangle2D.Double(Math.min(yymax, yy),
                        Math.min(xxmin, xx), Math.abs(yy - yymax),
                        Math.abs(xx - xxmin));
            }
            else {  // PlotOrientation.VERTICAL
                r[0] = new Rectangle2D.Double(Math.min(xxmin, xx),
                        Math.min(yymax, yy), Math.abs(xx - xxmin),
                        Math.abs(yy - yymax));
            }
            somethingToDraw = true;
        }
    }
    if (this.quadrantPaint[1] != null) {
        if (x < xAxis.getUpperBound() && y < yAxis.getUpperBound()) {
            if (this.orientation == PlotOrientation.HORIZONTAL) {
                r[1] = new Rectangle2D.Double(Math.min(yymax, yy),
                        Math.min(xxmax, xx), Math.abs(yy - yymax),
                        Math.abs(xx - xxmax));
            }
            else {  // PlotOrientation.VERTICAL
                r[1] = new Rectangle2D.Double(Math.min(xx, xxmax),
                        Math.min(yymax, yy), Math.abs(xx - xxmax),
                        Math.abs(yy - yymax));
            }
            somethingToDraw = true;
        }
    }
    if (this.quadrantPaint[2] != null) {
        if (x > xAxis.getLowerBound() && y > yAxis.getLowerBound()) {
            if (this.orientation == PlotOrientation.HORIZONTAL) {
                r[2] = new Rectangle2D.Double(Math.min(yymin, yy),
                        Math.min(xxmin, xx), Math.abs(yy - yymin),
                        Math.abs(xx - xxmin));
            }
            else {  // PlotOrientation.VERTICAL
                r[2] = new Rectangle2D.Double(Math.min(xxmin, xx),
                        Math.min(yymin, yy), Math.abs(xx - xxmin),
                        Math.abs(yy - yymin));
            }
            somethingToDraw = true;
        }
    }
    if (this.quadrantPaint[3] != null) {
        if (x < xAxis.getUpperBound() && y > yAxis.getLowerBound()) {
            if (this.orientation == PlotOrientation.HORIZONTAL) {
                r[3] = new Rectangle2D.Double(Math.min(yymin, yy),
                        Math.min(xxmax, xx), Math.abs(yy - yymin),
                        Math.abs(xx - xxmax));
            }
            else {  // PlotOrientation.VERTICAL
                r[3] = new Rectangle2D.Double(Math.min(xx, xxmax),
                        Math.min(yymin, yy), Math.abs(xx - xxmax),
                        Math.abs(yy - yymin));
            }
            somethingToDraw = true;
        }
    }
    
    if (somethingToDraw) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                getBackgroundAlpha()));
        for (int i = 0; i < 4; i++) {
            if (this.quadrantPaint[i] != null && r[i] != null) {
                g2.setPaint(this.quadrantPaint[i]);
                g2.fill(r[i]);
            }
        }
        g2.setComposite(originalComposite);
    }
}