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

        QuadrantDrawingContext context = createDrawingContext(xAxis, yAxis, area);
        
        Rectangle2D[] rectangles = new Rectangle2D[4];
        boolean somethingToDraw = calculateQuadrantRectangles(context, rectangles);
        
        if (somethingToDraw) {
            drawQuadrantRectangles(g2, rectangles);
        }
    }
    
    private QuadrantDrawingContext createDrawingContext(ValueAxis xAxis, ValueAxis yAxis, Rectangle2D area) {
        double x = xAxis.getRange().constrain(this.quadrantOrigin.getX());
        double xx = xAxis.valueToJava2D(x, area, getDomainAxisEdge());
        double y = yAxis.getRange().constrain(this.quadrantOrigin.getY());
        double yy = yAxis.valueToJava2D(y, area, getRangeAxisEdge());
        
        double xxmin = xAxis.valueToJava2D(xAxis.getLowerBound(), area, getDomainAxisEdge());
        double xxmax = xAxis.valueToJava2D(xAxis.getUpperBound(), area, getDomainAxisEdge());
        double yymin = yAxis.valueToJava2D(yAxis.getLowerBound(), area, getRangeAxisEdge());
        double yymax = yAxis.valueToJava2D(yAxis.getUpperBound(), area, getRangeAxisEdge());
        
        return new QuadrantDrawingContext(x, y, xx, yy, xxmin, xxmax, yymin, yymax);
    }
    
    private boolean calculateQuadrantRectangles(QuadrantDrawingContext context, Rectangle2D[] rectangles) {
        boolean somethingToDraw = false;
        
        for (int i = 0; i < 4; i++) {
            if (this.quadrantPaint[i] != null) {
                Rectangle2D rectangle = createQuadrantRectangle(i, context);
                if (rectangle != null) {
                    rectangles[i] = rectangle;
                    somethingToDraw = true;
                }
            }
        }
        
        return somethingToDraw;
    }
    
    private Rectangle2D createQuadrantRectangle(int quadrantIndex, QuadrantDrawingContext context) {
        switch (quadrantIndex) {
            case 0:
                if (context.x > context.getXMin() && context.y < context.getYMax()) {
                    return createOrientedRectangle(context.yyMax, context.yy, context.xxMin, context.xx);
                }
                break;
            case 1:
                if (context.x < context.getXMax() && context.y < context.getYMax()) {
                    return createOrientedRectangle(context.yyMax, context.yy, context.xx, context.xxMax);
                }
                break;
            case 2:
                if (context.x > context.getXMin() && context.y > context.getYMin()) {
                    return createOrientedRectangle(context.yyMin, context.yy, context.xxMin, context.xx);
                }
                break;
            case 3:
                if (context.x < context.getXMax() && context.y > context.getYMin()) {
                    return createOrientedRectangle(context.yyMin, context.yy, context.xx, context.xxMax);
                }
                break;
        }
        return null;
    }
    
    private Rectangle2D createOrientedRectangle(double rectY1, double rectY2, double rectX1, double rectX2) {
        if (this.orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(
                Math.min(rectY1, rectY2),
                Math.min(rectX1, rectX2),
                Math.abs(rectY2 - rectY1),
                Math.abs(rectX2 - rectX1)
            );
        } else {
            return new Rectangle2D.Double(
                Math.min(rectX1, rectX2),
                Math.min(rectY1, rectY2),
                Math.abs(rectX2 - rectX1),
                Math.abs(rectY2 - rectY1)
            );
        }
    }
    
    private void drawQuadrantRectangles(Graphics2D g2, Rectangle2D[] rectangles) {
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
    
    private static class QuadrantDrawingContext {
        final double x, y, xx, yy, xxMin, xxMax, yyMin, yyMax;
        
        QuadrantDrawingContext(double x, double y, double xx, double yy, 
                              double xxMin, double xxMax, double yyMin, double yyMax) {
            this.x = x;
            this.y = y;
            this.xx = xx;
            this.yy = yy;
            this.xxMin = xxMin;
            this.xxMax = xxMax;
            this.yyMin = yyMin;
            this.yyMax = yyMax;
        }
        
        double getXMin() { return xxMin; }
        double getXMax() { return xxMax; }
        double getYMin() { return yyMin; }
        double getYMax() { return yyMax; }
    }