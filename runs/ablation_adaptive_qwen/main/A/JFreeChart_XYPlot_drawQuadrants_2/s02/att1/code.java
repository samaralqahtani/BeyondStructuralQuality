* @see #setQuadrantOrigin(Point2D)
     * @see #setQuadrantPaint(int, Paint)
     */
    protected void drawQuadrants(Graphics2D g2, Rectangle2D area)
{
        ValueAxis xAxis = getDomainAxis();
        ValueAxis yAxis = getRangeAxis();
        
        if (xAxis == null || yAxis == null) {
            return;
        }
        
        QuadrantDrawer drawer = new QuadrantDrawer(g2, area, xAxis, yAxis, this);
        drawer.drawQuadrants();
    }
    
    private static class QuadrantDrawer {
        private final Graphics2D g2;
        private final Rectangle2D area;
        private final ValueAxis xAxis;
        private final ValueAxis yAxis;
        private final Plot plot;
        
        private final double x, xx, y, yy;
        private final double xxmin, xxmax, yymin, yymax;
        private boolean somethingToDraw = false;
        
        public QuadrantDrawer(Graphics2D g2, Rectangle2D area, ValueAxis xAxis, 
                             ValueAxis yAxis, Plot plot) {
            this.g2 = g2;
            this.area = area;
            this.xAxis = xAxis;
            this.yAxis = yAxis;
            this.plot = plot;
            
            this.x = xAxis.getRange().constrain(plot.quadrantOrigin.getX());
            this.xx = xAxis.valueToJava2D(x, area, plot.getDomainAxisEdge());
            this.y = yAxis.getRange().constrain(plot.quadrantOrigin.getY());
            this.yy = yAxis.valueToJava2D(y, area, plot.getRangeAxisEdge());
            
            this.xxmin = xAxis.valueToJava2D(xAxis.getLowerBound(), area, plot.getDomainAxisEdge());
            this.xxmax = xAxis.valueToJava2D(xAxis.getUpperBound(), area, plot.getDomainAxisEdge());
            this.yymin = yAxis.valueToJava2D(yAxis.getLowerBound(), area, plot.getRangeAxisEdge());
            this.yymax = yAxis.valueToJava2D(yAxis.getUpperBound(), area, plot.getRangeAxisEdge());
        }
        
        public void drawQuadrants() {
            Rectangle2D[] rectangles = new Rectangle2D[4];
            
            rectangles[0] = createQuadrant0Rectangle();
            rectangles[1] = createQuadrant1Rectangle();
            rectangles[2] = createQuadrant2Rectangle();
            rectangles[3] = createQuadrant3Rectangle();
            
            if (somethingToDraw) {
                drawRectangles(rectangles);
            }
        }
        
        private Rectangle2D createQuadrant0Rectangle() {
            if (plot.quadrantPaint[0] != null && x > xAxis.getLowerBound() && y < yAxis.getUpperBound()) {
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
            if (plot.quadrantPaint[1] != null && x < xAxis.getUpperBound() && y < yAxis.getUpperBound()) {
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
            if (plot.quadrantPaint[2] != null && x > xAxis.getLowerBound() && y > yAxis.getLowerBound()) {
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
            if (plot.quadrantPaint[3] != null && x < xAxis.getUpperBound() && y > yAxis.getLowerBound()) {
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
        
        private void drawRectangles(Rectangle2D[] rectangles) {
            Composite originalComposite = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 
                              plot.getBackgroundAlpha()));
            
            for (int i = 0; i < 4; i++) {
                if (plot.quadrantPaint[i] != null && rectangles[i] != null) {
                    g2.setPaint(plot.quadrantPaint[i]);
                    g2.fill(rectangles[i]);
                }
            }
            
            g2.setComposite(originalComposite);
        }
    }