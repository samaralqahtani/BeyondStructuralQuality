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
        return;
    }

    // Setup for collecting optional entity info
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();
    
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    if (dataset instanceof OHLCDataset) {
        drawOHLCItem(g2, dataArea, dataset, series, item, domainAxis, rangeAxis, 
                     plot, orientation, location, itemPaint, entities);
    } else {
        drawLineItem(g2, dataArea, dataset, series, item, domainAxis, rangeAxis, 
                     plot, orientation, location);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void drawOHLCItem(Graphics2D g2, Rectangle2D dataArea, XYDataset dataset, 
                          int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis,
                          XYPlot plot, PlotOrientation orientation, RectangleEdge location, 
                          Paint itemPaint, EntityCollection entities) {
    
    OHLCDataset hld = (OHLCDataset) dataset;
    
    // Draw high-low line
    Shape entityArea = drawHighLowLine(g2, dataArea, hld, series, item, rangeAxis, 
                                       location, orientation, domainAxis);
    
    // Draw open tick
    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataArea, hld, series, item, rangeAxis, location, 
                     orientation, domainAxis, itemPaint);
    }
    
    // Draw close tick
    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataArea, hld, series, item, rangeAxis, location, 
                      orientation, domainAxis, itemPaint);
    }
    
    // Add entity if needed
    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private Shape drawHighLowLine(Graphics2D g2, Rectangle2D dataArea, OHLCDataset hld,
                               int series, int item, ValueAxis rangeAxis, 
                               RectangleEdge location, PlotOrientation orientation,
                               ValueAxis domainAxis) {
    
    double x = hld.getXValue(series, item);
    double xx = domainAxis.valueToJava2D(x, dataArea, domainAxis.getAxisEdge());
    
    double yHigh = hld.getHighValue(series, item);
    double yLow = hld.getLowValue(series, item);
    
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
                Math.min(yyLow, yyHigh), 2.0,
                Math.abs(yyHigh - yyLow));
    }
    
    return entityArea;
}

private void drawOpenTick(Graphics2D g2, Rectangle2D dataArea, OHLCDataset hld,
                          int series, int item, ValueAxis rangeAxis, 
                          RectangleEdge location, PlotOrientation orientation,
                          ValueAxis domainAxis, Paint itemPaint) {
    
    double x = hld.getXValue(series, item);
    double xx = domainAxis.valueToJava2D(x, dataArea, domainAxis.getAxisEdge());
    
    double yOpen = hld.getOpenValue(series, item);
    if (Double.isNaN(yOpen)) {
        return;
    }
    
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
    
    Paint paint = (this.openTickPaint != null) ? this.openTickPaint : itemPaint;
    g2.setPaint(paint);
    
    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
    }
}

private void drawCloseTick(Graphics2D g2, Rectangle2D dataArea, OHLCDataset hld,
                           int series, int item, ValueAxis rangeAxis, 
                           RectangleEdge location, PlotOrientation orientation,
                           ValueAxis domainAxis, Paint itemPaint) {
    
    double x = hld.getXValue(series, item);
    double xx = domainAxis.valueToJava2D(x, dataArea, domainAxis.getAxisEdge());
    
    double yClose = hld.getCloseValue(series, item);
    if (Double.isNaN(yClose)) {
        return;
    }
    
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
    
    Paint paint = (this.closeTickPaint != null) ? this.closeTickPaint : itemPaint;
    g2.setPaint(paint);
    
    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
}

private void drawLineItem(Graphics2D g2, Rectangle2D dataArea, XYDataset dataset,
                          int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis,
                          XYPlot plot, PlotOrientation orientation, RectangleEdge location) {
    
    if (item <= 0) {
        return;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    double x = dataset.getXValue(series, item);
    
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return;
    }
    
    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
}