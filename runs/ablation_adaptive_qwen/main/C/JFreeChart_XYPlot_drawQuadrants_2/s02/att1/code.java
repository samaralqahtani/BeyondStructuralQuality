protected void drawQuadrants(Graphics2D g2, Rectangle2D area)
{
    ValueAxis xAxis = getDomainAxis();
    if (xAxis == null) {
        return;
    }
    
    ValueAxis yAxis = getRangeAxis();
    if (yAxis == null) {
        return;
    }

    QuadrantDrawer drawer = new QuadrantDrawer(this, xAxis, yAxis, area);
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
    private final ValueAxis xAxis;
    private final ValueAxis yAxis;
    private final Rectangle2D area;
    private final double x, xx, y, yy;
    private final double xxmin, xxmax, yymin, yymax;
    private final Rectangle2D[] rectangles;
    private boolean hasQuadrantsToDraw;

    public QuadrantDrawer(XYPlot plot, ValueAxis xAxis, ValueAxis yAxis, Rectangle2D area) {
        this.plot = plot;
        this.xAxis = xAxis;
        this.yAxis = yAxis;
        this.area = area;
        this.rectangles = new Rectangle2D[4];
        
        // Calculate constrained coordinates
        this.x = xAxis.getRange().constrain(plot.quadrantOrigin.getX());
        this.xx = xAxis.valueToJava2D(x, area, plot.getDomainAxisEdge());
        this.y = yAxis.getRange().constrain(plot.quadrantOrigin.getY());
        this.yy = yAxis.valueToJava2D(y, area, plot.getRangeAxisEdge());

        // Calculate axis bounds
        double xmin = xAxis.getLowerBound();
        this.xxmin = xAxis.valueToJava2D(xmin, area, plot.getDomainAxisEdge());
        double xmax = xAxis.getUpperBound();
        this.xxmax = xAxis.valueToJava2D(xmax, area, plot.getDomainAxisEdge());
        double ymin = yAxis.getLowerBound();
        this.yymin = yAxis.valueToJava2D(ymin, area, plot.getRangeAxisEdge());
        double ymax = yAxis.getUpperBound();
        this.yymax = yAxis.valueToJava2D(ymax, area, plot.getRangeAxisEdge());

        calculateQuadrants();
    }

    private void calculateQuadrants() {
        double xmin = xAxis.getLowerBound();
        double xmax = xAxis.getUpperBound();
        double ymin = yAxis.getLowerBound();
        double ymax = yAxis.getUpperBound();

        // Quadrant 0
        if (plot.quadrantPaint[0] != null && x > xmin && y < ymax) {
            rectangles[0] = createRectangle(xxmin, xx, yymax, yy);
            hasQuadrantsToDraw = true;
        }

        // Quadrant 1
        if (plot.quadrantPaint[1] != null && x < xmax && y < ymax) {
            rectangles[1] = createRectangle(xx, xxmax, yymax, yy);
            hasQuadrantsToDraw = true;
        }

        // Quadrant 2
        if (plot.quadrantPaint[2] != null && x > xmin && y > ymin) {
            rectangles[2] = createRectangle(xxmin, xx, yymin, yy);
            hasQuadrantsToDraw = true;
        }

        // Quadrant 3
        if (plot.quadrantPaint[3] != null && x < xmax && y > ymin) {
            rectangles[3] = createRectangle(xx, xxmax, yymin, yy);
            hasQuadrantsToDraw = true;
        }
    }

    private Rectangle2D createRectangle(double x1, double x2, double y1, double y2) {
        if (plot.orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(
                Math.min(y1, y2), Math.min(x1, x2),
                Math.abs(y2 - y1), Math.abs(x2 - x1));
        } else {
            return new Rectangle2D.Double(
                Math.min(x1, x2), Math.min(y1, y2),
                Math.abs(x2 - x1), Math.abs(y2 - y1));
        }
    }

    public boolean hasQuadrantsToDraw() {
        return hasQuadrantsToDraw;
    }

    public Rectangle2D getQuadrantRectangle(int index) {
        return rectangles[index];
    }
}