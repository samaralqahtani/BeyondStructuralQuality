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

    double xx = domainAxis.valueToJava2D(dataset.getXValue(series, item), 
                                         dataArea, plot.getDomainAxisEdge());
    
    Shape entityArea = null;
    EntityCollection entities = getEntityCollection(info);
    
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();
    
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    if (dataset instanceof OHLCDataset) {
        entityArea = drawOHLCItem(g2, (OHLCDataset) dataset, series, item, 
                                  dataArea, xx, orientation, location, rangeAxis);
    } else {
        entityArea = drawLineItem(g2, dataset, series, item, dataArea, 
                                 xx, orientation, location, rangeAxis);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isXValueInRange(XYDataset dataset, int series, int item, 
                               ValueAxis domainAxis) {
    double x = dataset.getXValue(series, item);
    return domainAxis.getRange().contains(x);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private Shape drawOHLCItem(Graphics2D g2, OHLCDataset dataset, int series, int item,
                          Rectangle2D dataArea, double xx, PlotOrientation orientation,
                          RectangleEdge location, ValueAxis rangeAxis) {
    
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
                                              Math.min(yyLow, yyHigh), 2.0,
                                              Math.abs(yyHigh - yyLow));
        }
    }
    
    drawOpenTick(g2, dataset, series, item, dataArea, xx, orientation, location, rangeAxis);
    drawCloseTick(g2, dataset, series, item, dataArea, xx, orientation, location, rangeAxis);
    
    return entityArea;
}

private void drawOpenTick(Graphics2D g2, OHLCDataset dataset, int series, int item,
                         Rectangle2D dataArea, double xx, PlotOrientation orientation,
                         RectangleEdge location, ValueAxis rangeAxis) {
    
    if (!getDrawOpenTicks()) {
        return;
    }
    
    double yOpen = dataset.getOpenValue(series, item);
    if (Double.isNaN(yOpen)) {
        return;
    }
    
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
    setTickPaint(g2, this.openTickPaint);
    
    double delta = getTickLength();
    if (rangeAxis.isInverted()) {
        delta = -delta;
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
    }
}

private void drawCloseTick(Graphics2D g2, OHLCDataset dataset, int series, int item,
                          Rectangle2D dataArea, double xx, PlotOrientation orientation,
                          RectangleEdge location, ValueAxis rangeAxis) {
    
    if (!getDrawCloseTicks()) {
        return;
    }
    
    double yClose = dataset.getCloseValue(series, item);
    if (Double.isNaN(yClose)) {
        return;
    }
    
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
    setTickPaint(g2, this.closeTickPaint);
    
    double delta = getTickLength();
    if (rangeAxis.isInverted()) {
        delta = -delta;
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
}

private void setTickPaint(Graphics2D g2, Paint tickPaint) {
    if (tickPaint != null) {
        g2.setPaint(tickPaint);
    }
}

private Shape drawLineItem(Graphics2D g2, XYDataset dataset, int series, int item,
                          Rectangle2D dataArea, double xx, PlotOrientation orientation,
                          RectangleEdge location, ValueAxis rangeAxis) {
    
    if (item <= 0) {
        return null;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return null;
    }
    
    double xx0 = rangeAxis.valueToJava2D(x0, dataArea, location);
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
    
    return null;
}