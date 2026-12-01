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
    
    QuadrantDrawer drawer = new QuadrantDrawer(xAxis, yAxis, area, x, y, this.orientation);
    Rectangle2D[] rectangles = new Rectangle2D[4];
    boolean hasRectangles = false;
    
    for (int i = 0; i < 4; i++) {
        if (this.quadrantPaint[i] != null) {
            rectangles[i] = drawer.createRectangle(i);
            if (rectangles[i] != null) {
                hasRectangles = true;
            }
        }
    }
    
    if (hasRectangles) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getBackgroundAlpha()));
        
        for (int i = 0; i < 4; i++) {
            if (this.quadrantPaint[i] != null && rectangles[i] != null) {
                g2.setPaint(this.quadrantPaint[i]);
                g2.fill(rectangles[i]);
            }
        }
        
        g2.setComposite(originalComposite);
    }
}

private static class QuadrantDrawer {
    private final ValueAxis xAxis;
    private final ValueAxis yAxis;
    private final Rectangle2D area;
    private final double x;
    private final double y;
    private final PlotOrientation orientation;
    
    private final double xx;
    private final double yy;
    private final double xxmin;
    private final double xxmax;
    private final double yymin;
    private final double yymax;
    
    public QuadrantDrawer(ValueAxis xAxis, ValueAxis yAxis, Rectangle2D area, 
                         double x, double y, PlotOrientation orientation) {
        this.xAxis = xAxis;
        this.yAxis = yAxis;
        this.area = area;
        this.x = x;
        this.y = y;
        this.orientation = orientation;
        
        this.xx = xAxis.valueToJava2D(x, area, getDomainAxisEdgeFromOrientation(orientation));
        this.yy = yAxis.valueToJava2D(y, area, getRangeAxisEdgeFromOrientation(orientation));
        this.xxmin = xAxis.valueToJava2D(xAxis.getLowerBound(), area, getDomainAxisEdgeFromOrientation(orientation));
        this.xxmax = xAxis.valueToJava2D(xAxis.getUpperBound(), area, getDomainAxisEdgeFromOrientation(orientation));
        this.yymin = yAxis.valueToJava2D(yAxis.getLowerBound(), area, getRangeAxisEdgeFromOrientation(orientation));
        this.yymax = yAxis.valueToJava2D(yAxis.getUpperBound(), area, getRangeAxisEdgeFromOrientation(orientation));
    }
    
    private static RectangleEdge getDomainAxisEdgeFromOrientation(PlotOrientation orientation) {
        return (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.BOTTOM : RectangleEdge.LEFT;
    }
    
    private static RectangleEdge getRangeAxisEdgeFromOrientation(PlotOrientation orientation) {
        return (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;
    }
    
    public Rectangle2D createRectangle(int quadrantIndex) {
        switch (quadrantIndex) {
            case 0:
                return createQuadrant0();
            case 1:
                return createQuadrant1();
            case 2:
                return createQuadrant2();
            case 3:
                return createQuadrant3();
            default:
                return null;
        }
    }
    
    private Rectangle2D createQuadrant0() {
        if (x > xAxis.getLowerBound() && y < yAxis.getUpperBound()) {
            if (orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymax, yy), Math.min(xxmin, xx),
                    Math.abs(yy - yymax), Math.abs(xx - xxmin));
            } else {
                return new Rectangle2D.Double(
                    Math.min(xxmin, xx), Math.min(yymax, yy),
                    Math.abs(xx - xxmin), Math.abs(yy - yymax));
            }
        }
        return null;
    }
    
    private Rectangle2D createQuadrant1() {
        if (x < xAxis.getUpperBound() && y < yAxis.getUpperBound()) {
            if (orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymax, yy), Math.min(xxmax, xx),
                    Math.abs(yy - yymax), Math.abs(xx - xxmax));
            } else {
                return new Rectangle2D.Double(
                    Math.min(xx, xxmax), Math.min(yymax, yy),
                    Math.abs(xx - xxmax), Math.abs(yy - yymax));
            }
        }
        return null;
    }
    
    private Rectangle2D createQuadrant2() {
        if (x > xAxis.getLowerBound() && y > yAxis.getLowerBound()) {
            if (orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymin, yy), Math.min(xxmin, xx),
                    Math.abs(yy - yymin), Math.abs(xx - xxmin));
            } else {
                return new Rectangle2D.Double(
                    Math.min(xxmin, xx), Math.min(yymin, yy),
                    Math.abs(xx - xxmin), Math.abs(yy - yymin));
            }
        }
        return null;
    }
    
    private Rectangle2D createQuadrant3() {
        if (x < xAxis.getUpperBound() && y > yAxis.getLowerBound()) {
            if (orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymin, yy), Math.min(xxmax, xx),
                    Math.abs(yy - yymin), Math.abs(xx - xxmax));
            } else {
                return new Rectangle2D.Double(
                    Math.min(xx, xxmax), Math.min(yymin, yy),
                    Math.abs(xx - xxmax), Math.abs(yy - yymin));
            }
        }
        return null;
    }
}