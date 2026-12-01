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

    if (!isXValueInRange(dataset, series, item, domainAxis)) {
        return;
    }

    double x = dataset.getXValue(series, item);
    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());

    Shape entityArea = null;
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    if (dataset instanceof OHLCDataset) {
        entityArea = drawOHLCDataset(g2, (OHLCDataset) dataset, dataArea, 
                                   plot, domainAxis, rangeAxis, series, item, 
                                   xx, itemPaint, orientation, location);
    } else {
        entityArea = drawRegularDataset(g2, dataset, dataArea, plot, 
                                       domainAxis, rangeAxis, series, item, 
                                       xx, orientation, location);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isXValueInRange(XYDataset dataset, int series, int item, ValueAxis domainAxis) {
    double x = dataset.getXValue(series, item);
    return domainAxis.getRange().contains(x);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private Shape drawOHLCDataset(Graphics2D g2, OHLCDataset dataset, Rectangle2D dataArea,
                             XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             int series, int item, double xx, Paint itemPaint,
                             PlotOrientation orientation, RectangleEdge location) {
    
    Shape entityArea = null;
    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);
    
    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
        entityArea = drawHighLowLine(g2, xx, yyHigh, yyLow, orientation);
    }

    drawOpenTick(g2, dataset, dataArea, domainAxis, rangeAxis, series, item, 
                 xx, itemPaint, orientation, location);
    drawCloseTick(g2, dataset, dataArea, domainAxis, rangeAxis, series, item, 
                  xx, itemPaint, orientation, location);
                  
    return entityArea;
}

private Shape drawHighLowLine(Graphics2D g2, double xx, double yyHigh, double yyLow,
                             PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
        return new Rectangle2D.Double(Math.min(yyLow, yyHigh), xx - 1.0, 
                                     Math.abs(yyHigh - yyLow), 2.0);
    } else {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
        return new Rectangle2D.Double(xx - 1.0, Math.min(yyLow, yyHigh), 
                                     2.0, Math.abs(yyHigh - yyLow));
    }
}

private void drawOpenTick(Graphics2D g2, OHLCDataset dataset, Rectangle2D dataArea,
                         ValueAxis domainAxis, ValueAxis rangeAxis, int series, int item,
                         double xx, Paint itemPaint, PlotOrientation orientation,
                         RectangleEdge location) {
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
    } else {
        g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
    }
}

private void drawCloseTick(Graphics2D g2, OHLCDataset dataset, Rectangle2D dataArea,
                          ValueAxis domainAxis, ValueAxis rangeAxis, int series, int item,
                          double xx, Paint itemPaint, PlotOrientation orientation,
                          RectangleEdge location) {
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
    } else {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
}

private Shape drawRegularDataset(Graphics2D g2, XYDataset dataset, Rectangle2D dataArea,
                                XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                int series, int item, double xx, 
                                PlotOrientation orientation, RectangleEdge location) {
    if (item <= 0) {
        return null;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return null;
    }
    
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
    
    return null;
}