protected void drawQuadrants(Graphics2D g2, Rectangle2D area)
{
    ValueAxis xAxis = getDomainAxis();
    ValueAxis yAxis = getRangeAxis();
    
    if (xAxis == null || yAxis == null) {
        return;
    }
    
    double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
    double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
    
    QuadrantDrawer drawer = new QuadrantDrawer(this, area, x, y, xAxis, yAxis);
    
    if (drawer.hasQuadrantsToDraw()) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 
                getBackgroundAlpha()));
        
        for (int i = 0; i < 4; i++) {
            if (this.quadrantPaint[i] != null) {
                Rectangle2D quadRect = drawer.getQuadrantRectangle(i);
                if (quadRect != null) {
                    g2.setPaint(this.quadrantPaint[i]);
                    g2.fill(quadRect);
                }
            }
        }
        
        g2.setComposite(originalComposite);
    }
}

private static class QuadrantDrawer {
    private final XYPlot plot;
    private final Rectangle2D area;
    private final double x, y;
    private final ValueAxis xAxis, yAxis;
    private final double xx, yy, xxmin, xxmax, yymin, yymax;
    private final boolean[] quadrantNeedsDrawing;
    private final Rectangle2D[] rectangles;
    
    QuadrantDrawer(XYPlot plot, Rectangle2D area, double x, double y, 
                   ValueAxis xAxis, ValueAxis yAxis) {
        this.plot = plot;
        this.area = area;
        this.x = x;
        this.y = y;
        this.xAxis = xAxis;
        this.yAxis = yAxis;
        
        this.xx = xAxis.valueToJava2D(x, area, plot.getDomainAxisEdge());
        this.yy = yAxis.valueToJava2D(y, area, plot.getRangeAxisEdge());
        
        double xmin = xAxis.getLowerBound();
        double xmax = xAxis.getUpperBound();
        double ymin = yAxis.getLowerBound();
        double ymax = yAxis.getUpperBound();
        
        this.xxmin = xAxis.valueToJava2D(xmin, area, plot.getDomainAxisEdge());
        this.xxmax = xAxis.valueToJava2D(xmax, area, plot.getDomainAxisEdge());
        this.yymin = yAxis.valueToJava2D(ymin, area, plot.getRangeAxisEdge());
        this.yymax = yAxis.valueToJava2D(ymax, area, plot.getRangeAxisEdge());
        
        this.quadrantNeedsDrawing = new boolean[4];
        this.rectangles = new Rectangle2D[4];
        
        calculateQuadrants();
    }
    
    private void calculateQuadrants() {
        if (plot.quadrantPaint[0] != null) {
            double xmin = xAxis.getLowerBound();
            double ymax = yAxis.getUpperBound();
            if (x > xmin && y < ymax) {
                rectangles[0] = createQuadrantRectangle(
                    Math.min(xxmin, xx), Math.min(yymax, yy),
                    Math.abs(xx - xxmin), Math.abs(yy - yymax),
                    Math.min(yymax, yy), Math.min(xxmin, xx),
                    Math.abs(yy - yymax), Math.abs(xx - xxmin)
                );
                quadrantNeedsDrawing[0] = true;
            }
        }
        
        if (plot.quadrantPaint[1] != null) {
            double xmax = xAxis.getUpperBound();
            double ymax = yAxis.getUpperBound();
            if (x < xmax && y < ymax) {
                rectangles[1] = createQuadrantRectangle(
                    Math.min(xx, xxmax), Math.min(yymax, yy),
                    Math.abs(xx - xxmax), Math.abs(yy - yymax),
                    Math.min(yymax, yy), Math.min(xxmax, xx),
                    Math.abs(yy - yymax), Math.abs(xx - xxmax)
                );
                quadrantNeedsDrawing[1] = true;
            }
        }
        
        if (plot.quadrantPaint[2] != null) {
            double xmin = xAxis.getLowerBound();
            double ymin = yAxis.getLowerBound();
            if (x > xmin && y > ymin) {
                rectangles[2] = createQuadrantRectangle(
                    Math.min(xxmin, xx), Math.min(yymin, yy),
                    Math.abs(xx - xxmin), Math.abs(yy - yymin),
                    Math.min(yymin, yy), Math.min(xxmin, xx),
                    Math.abs(yy - yymin), Math.abs(xx - xxmin)
                );
                quadrantNeedsDrawing[2] = true;
            }
        }
        
        if (plot.quadrantPaint[3] != null) {
            double xmax = xAxis.getUpperBound();
            double ymin = yAxis.getLowerBound();
            if (x < xmax && y > ymin) {
                rectangles[3] = createQuadrantRectangle(
                    Math.min(xx, xxmax), Math.min(yymin, yy),
                    Math.abs(xx - xxmax), Math.abs(yy - yymin),
                    Math.min(yymin, yy), Math.min(xxmax, xx),
                    Math.abs(yy - yymin), Math.abs(xx - xxmax)
                );
                quadrantNeedsDrawing[3] = true;
            }
        }
    }
    
    private Rectangle2D createQuadrantRectangle(double hX, double hY, double hW, double hH,
                                               double vX, double vY, double vW, double vH) {
        if (plot.orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(vX, vY, vW, vH);
        } else {
            return new Rectangle2D.Double(hX, hY, hW, hH);
        }
    }
    
    boolean hasQuadrantsToDraw() {
        return quadrantNeedsDrawing[0] || quadrantNeedsDrawing[1] || 
               quadrantNeedsDrawing[2] || quadrantNeedsDrawing[3];
    }
    
    Rectangle2D getQuadrantRectangle(int index) {
        return rectangles[index];
    }
}