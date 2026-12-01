public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    double x = dataset.getXValue(series, item);
    if (!domainAxis.getRange().contains(x)) {
        return;    // the x value is not within the axis range
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();
    
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    Shape entityArea = null;
    EntityCollection entities = (info != null) ? 
        info.getOwner().getEntityCollection() : null;

    if (dataset instanceof OHLCDataset) {
        entityArea = drawOHLCItem(g2, (OHLCDataset) dataset, series, item,
                domainAxis, rangeAxis, dataArea, location, orientation, itemPaint, plot);
    } else {
        drawLineConnectingPoints(g2, dataset, series, item, domainAxis, 
                rangeAxis, dataArea, location, orientation, plot);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private Shape drawOHLCItem(Graphics2D g2, OHLCDataset dataset, int series, 
        int item, ValueAxis domainAxis, ValueAxis rangeAxis, 
        Rectangle2D dataArea, RectangleEdge location, 
        PlotOrientation orientation, Paint itemPaint, XYPlot plot) {
    
    double x = dataset.getXValue(series, item);
    double xx = domainAxis.valueToJava2D(x, dataArea, 
            plot.getDomainAxisEdge());
            
    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);
    
    if (Double.isNaN(yHigh) || Double.isNaN(yLow)) {
        return null;
    }
    
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
    
    Shape entityArea = null;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
        entityArea = new Rectangle2D.Double(Math.min(yyLow, yyHigh),
                xx - 1.0, Math.abs(yyHigh - yyLow), 2.0);
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
        entityArea = new Rectangle2D.Double(xx - 1.0,
                Math.min(yyLow, yyHigh), 2.0, Math.abs(yyHigh - yyLow));
    }
    
    drawOpenCloseTicks(g2, dataset, series, item, domainAxis, rangeAxis, 
            dataArea, location, orientation, xx, itemPaint, plot);
            
    return entityArea;
}

private void drawOpenCloseTicks(Graphics2D g2, OHLCDataset dataset, int series,
        int item, ValueAxis domainAxis, ValueAxis rangeAxis,
        Rectangle2D dataArea, RectangleEdge location, 
        PlotOrientation orientation, double xx, Paint itemPaint, XYPlot plot) {
        
    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }
    
    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataset, series, item, rangeAxis, dataArea, 
                location, orientation, xx, delta, itemPaint);
    }
    
    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataset, series, item, rangeAxis, dataArea, 
                location, orientation, xx, delta, itemPaint);
    }
}

private void drawOpenTick(Graphics2D g2, OHLCDataset dataset, int series,
        int item, ValueAxis rangeAxis, Rectangle2D dataArea, 
        RectangleEdge location, PlotOrientation orientation, 
        double xx, double delta, Paint itemPaint) {
        
    double yOpen = dataset.getOpenValue(series, item);
    if (Double.isNaN(yOpen)) {
        return;
    }
    
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
    
    if (this.openTickPaint != null) {
        g2.setPaint(this.openTickPaint);
    } else {
        g2.setPaint(itemPaint);
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
    }
}

private void drawCloseTick(Graphics2D g2, OHLCDataset dataset, int series,
        int item, ValueAxis rangeAxis, Rectangle2D dataArea, 
        RectangleEdge location, PlotOrientation orientation, 
        double xx, double delta, Paint itemPaint) {
        
    double yClose = dataset.getCloseValue(series, item);
    if (Double.isNaN(yClose)) {
        return;
    }
    
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
    
    if (this.closeTickPaint != null) {
        g2.setPaint(this.closeTickPaint);
    } else {
        g2.setPaint(itemPaint);
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
}

private void drawLineConnectingPoints(Graphics2D g2, XYDataset dataset, 
        int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, 
        Rectangle2D dataArea, RectangleEdge location, 
        PlotOrientation orientation, XYPlot plot) {
        
    if (item <= 0) {
        return;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return;
    }
    
    double xx = domainAxis.valueToJava2D(dataset.getXValue(series, item), 
            dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, 
            plot.getDomainAxisEdge());
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
}