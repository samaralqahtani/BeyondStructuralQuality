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
    Rectangle2D[] rectangles = drawer.createQuadrantRectangles();

    if (drawer.hasSomethingToDraw()) {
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

private class QuadrantDrawer {
    private XYPlot plot;
    private ValueAxis xAxis;
    private ValueAxis yAxis;
    private Rectangle2D area;
    private boolean somethingToDraw;
    private double x, y, xx, yy;
    private double xmin, xxmin, xmax, xxmax;
    private double ymin, yymin, ymax, yymax;

    public QuadrantDrawer(XYPlot plot, ValueAxis xAxis, ValueAxis yAxis, Rectangle2D area) {
        this.plot = plot;
        this.xAxis = xAxis;
        this.yAxis = yAxis;
        this.area = area;
        initializeValues();
    }

    private void initializeValues() {
        x = xAxis.getRange().constrain(plot.quadrantOrigin.getX());
        xx = xAxis.valueToJava2D(x, area, plot.getDomainAxisEdge());

        y = yAxis.getRange().constrain(plot.quadrantOrigin.getY());
        yy = yAxis.valueToJava2D(y, area, plot.getRangeAxisEdge());

        xmin = xAxis.getLowerBound();
        xxmin = xAxis.valueToJava2D(xmin, area, plot.getDomainAxisEdge());

        xmax = xAxis.getUpperBound();
        xxmax = xAxis.valueToJava2D(xmax, area, plot.getDomainAxisEdge());

        ymin = yAxis.getLowerBound();
        yymin = yAxis.valueToJava2D(ymin, area, plot.getRangeAxisEdge());

        ymax = yAxis.getUpperBound();
        yymax = yAxis.valueToJava2D(ymax, area, plot.getRangeAxisEdge());
    }

    public Rectangle2D[] createQuadrantRectangles() {
        Rectangle2D[] rectangles = new Rectangle2D[4];
        
        rectangles[0] = createQuadrant0Rectangle();
        rectangles[1] = createQuadrant1Rectangle();
        rectangles[2] = createQuadrant2Rectangle();
        rectangles[3] = createQuadrant3Rectangle();
        
        return rectangles;
    }

    private Rectangle2D createQuadrant0Rectangle() {
        if (plot.quadrantPaint[0] != null && x > xmin && y < ymax) {
            somethingToDraw = true;
            if (plot.orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymax, yy), Math.min(xxmin, xx),
                    Math.abs(yy - yymax), Math.abs(xx - xxmin)
                );
            } else {
                return new Rectangle2D.Double(
                    Math.min(xxmin, xx), Math.min(yymax, yy),
                    Math.abs(xx - xxmin), Math.abs(yy - yymax)
                );
            }
        }
        return null;
    }

    private Rectangle2D createQuadrant1Rectangle() {
        if (plot.quadrantPaint[1] != null && x < xmax && y < ymax) {
            somethingToDraw = true;
            if (plot.orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymax, yy), Math.min(xxmax, xx),
                    Math.abs(yy - yymax), Math.abs(xx - xxmax)
                );
            } else {
                return new Rectangle2D.Double(
                    Math.min(xx, xxmax), Math.min(yymax, yy),
                    Math.abs(xx - xxmax), Math.abs(yy - yymax)
                );
            }
        }
        return null;
    }

    private Rectangle2D createQuadrant2Rectangle() {
        if (plot.quadrantPaint[2] != null && x > xmin && y > ymin) {
            somethingToDraw = true;
            if (plot.orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymin, yy), Math.min(xxmin, xx),
                    Math.abs(yy - yymin), Math.abs(xx - xxmin)
                );
            } else {
                return new Rectangle2D.Double(
                    Math.min(xxmin, xx), Math.min(yymin, yy),
                    Math.abs(xx - xxmin), Math.abs(yy - yymin)
                );
            }
        }
        return null;
    }

    private Rectangle2D createQuadrant3Rectangle() {
        if (plot.quadrantPaint[3] != null && x < xmax && y > ymin) {
            somethingToDraw = true;
            if (plot.orientation == PlotOrientation.HORIZONTAL) {
                return new Rectangle2D.Double(
                    Math.min(yymin, yy), Math.min(xxmax, xx),
                    Math.abs(yy - yymin), Math.abs(xx - xxmax)
                );
            } else {
                return new Rectangle2D.Double(
                    Math.min(xx, xxmax), Math.min(yymin, yy),
                    Math.abs(xx - xxmax), Math.abs(yy - yymin)
                );
            }
        }
        return null;
    }

    public boolean hasSomethingToDraw() {
        return somethingToDraw;
    }
}