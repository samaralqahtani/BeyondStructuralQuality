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

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    if (dataset instanceof OHLCDataset) {
        drawOHLCDataset(g2, dataArea, plot, domainAxis, rangeAxis, 
                       (OHLCDataset) dataset, series, item, orientation, location);
    } else {
        drawRegularDataset(g2, dataArea, plot, domainAxis, rangeAxis, 
                          dataset, series, item, orientation, location);
    }

    // Handle entity collection
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, null, dataset, series, item, 0.0, 0.0);
        }
    }
}

private void drawOHLCDataset(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                            ValueAxis domainAxis, ValueAxis rangeAxis,
                            OHLCDataset hld, int series, int item,
                            PlotOrientation orientation, RectangleEdge location) {
    
    double xx = domainAxis.valueToJava2D(hld.getXValue(series, item), dataArea,
                                        plot.getDomainAxisEdge());
    
    double yHigh = hld.getHighValue(series, item);
    double yLow = hld.getLowValue(series, item);
    
    if (Double.isNaN(yHigh) || Double.isNaN(yLow)) {
        return;
    }
    
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
    
    // Draw high-low line
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
    }
    
    // Draw open ticks
    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataArea, plot, domainAxis, hld, series, item, xx, orientation, location, rangeAxis);
    }
    
    // Draw close ticks
    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataArea, plot, domainAxis, hld, series, item, xx, orientation, location, rangeAxis);
    }
}

private void drawOpenTick(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                         ValueAxis domainAxis, OHLCDataset hld,
                         int series, int item, double xx,
                         PlotOrientation orientation, RectangleEdge location,
                         ValueAxis rangeAxis) {
    
    double yOpen = hld.getOpenValue(series, item);
    if (Double.isNaN(yOpen)) {
        return;
    }
    
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }
    
    Paint originalPaint = g2.getPaint();
    if (this.openTickPaint != null) {
        g2.setPaint(this.openTickPaint);
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
    }
    
    g2.setPaint(originalPaint);
}

private void drawCloseTick(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                          ValueAxis domainAxis, OHLCDataset hld,
                          int series, int item, double xx,
                          PlotOrientation orientation, RectangleEdge location,
                          ValueAxis rangeAxis) {
    
    double yClose = hld.getCloseValue(series, item);
    if (Double.isNaN(yClose)) {
        return;
    }
    
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }
    
    Paint originalPaint = g2.getPaint();
    if (this.closeTickPaint != null) {
        g2.setPaint(this.closeTickPaint);
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
    
    g2.setPaint(originalPaint);
}

private void drawRegularDataset(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                               ValueAxis domainAxis, ValueAxis rangeAxis,
                               XYDataset dataset, int series, int item,
                               PlotOrientation orientation, RectangleEdge location) {
    
    if (item <= 0) {
        return;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return;
    }
    
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double xx = domainAxis.valueToJava2D(dataset.getXValue(series, item), dataArea,
                                         plot.getDomainAxisEdge());
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
}