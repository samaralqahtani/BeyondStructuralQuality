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

    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    
    // Setup for collecting optional entity info
    Shape entityArea = null;
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    if (dataset instanceof OHLCDataset) {
        entityArea = drawOHLCDataset(g2, (OHLCDataset) dataset, series, item, 
                                   rangeAxis, dataArea, location, orientation, xx, itemPaint);
    } else {
        entityArea = drawRegularDataset(g2, dataset, series, item, domainAxis, 
                                      rangeAxis, dataArea, location, orientation, xx);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private Shape drawOHLCDataset(Graphics2D g2, OHLCDataset dataset, int series, int item,
                             ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location,
                             PlotOrientation orientation, double xx, Paint itemPaint) {
    
    Shape entityArea = null;
    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);
    
    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
            entityArea = new Rectangle2D.Double(Math.min(yyLow, yyHigh),
                    xx - 1.0, Math.abs(yyHigh - yyLow), 2.0);
        } else if (orientation == PlotOrientation.VERTICAL) {
            g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
            entityArea = new Rectangle2D.Double(xx - 1.0,
                    Math.min(yyLow, yyHigh), 2.0, Math.abs(yyHigh - yyLow));
        }
    }

    drawOpenTicks(g2, dataset, series, item, rangeAxis, dataArea, location, 
                  orientation, xx, itemPaint);
    drawCloseTicks(g2, dataset, series, item, rangeAxis, dataArea, location, 
                   orientation, xx, itemPaint);
    
    return entityArea;
}

private void drawOpenTicks(Graphics2D g2, OHLCDataset dataset, int series, int item,
                          ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location,
                          PlotOrientation orientation, double xx, Paint itemPaint) {
    
    if (!getDrawOpenTicks()) {
        return;
    }
    
    double yOpen = dataset.getOpenValue(series, item);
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

private void drawCloseTicks(Graphics2D g2, OHLCDataset dataset, int series, int item,
                           ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location,
                           PlotOrientation orientation, double xx, Paint itemPaint) {
    
    if (!getDrawCloseTicks()) {
        return;
    }
    
    double yClose = dataset.getCloseValue(series, item);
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

private Shape drawRegularDataset(Graphics2D g2, XYDataset dataset, int series, int item,
                                ValueAxis domainAxis, ValueAxis rangeAxis, 
                                Rectangle2D dataArea, RectangleEdge location,
                                PlotOrientation orientation, double xx) {
    
    if (item <= 0) {
        return null;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return null;
    }
    
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, domainAxis.getEdge());
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
    
    return null;
}