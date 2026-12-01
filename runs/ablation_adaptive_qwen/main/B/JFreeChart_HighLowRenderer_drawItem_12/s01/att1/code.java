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

    if (dataset instanceof OHLCDataset) {
        drawOHLCDataset(g2, dataArea, info, plot, domainAxis, rangeAxis, 
                       (OHLCDataset) dataset, series, item, crosshairState);
    } else {
        drawRegularDataset(g2, dataArea, plot, domainAxis, rangeAxis, 
                          dataset, series, item);
    }
}

private void drawOHLCDataset(Graphics2D g2, Rectangle2D dataArea, 
                            PlotRenderingInfo info, XYPlot plot, 
                            ValueAxis domainAxis, ValueAxis rangeAxis, 
                            OHLCDataset dataset, int series, int item, 
                            CrosshairState crosshairState) {
    
    double x = dataset.getXValue(series, item);
    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);
    
    Shape entityArea = null;
    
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

    drawOpenTicks(g2, dataArea, plot, rangeAxis, dataset, series, item, 
                  itemPaint, orientation, location, xx);
    
    drawCloseTicks(g2, dataArea, plot, rangeAxis, dataset, series, item, 
                   itemPaint, orientation, location, xx);

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private void drawOpenTicks(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                          ValueAxis rangeAxis, OHLCDataset dataset, int series, 
                          int item, Paint itemPaint, PlotOrientation orientation, 
                          RectangleEdge location, double xx) {
    
    if (!getDrawOpenTicks()) {
        return;
    }
    
    double yOpen = dataset.getOpenValue(series, item);
    if (Double.isNaN(yOpen)) {
        return;
    }
    
    double delta = getTickLength();
    if (plot.getDomainAxis().isInverted()) {
        delta = -delta;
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

private void drawCloseTicks(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                           ValueAxis rangeAxis, OHLCDataset dataset, int series, 
                           int item, Paint itemPaint, PlotOrientation orientation, 
                           RectangleEdge location, double xx) {
    
    if (!getDrawCloseTicks()) {
        return;
    }
    
    double yClose = dataset.getCloseValue(series, item);
    if (Double.isNaN(yClose)) {
        return;
    }
    
    double delta = getTickLength();
    if (plot.getDomainAxis().isInverted()) {
        delta = -delta;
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

private void drawRegularDataset(Graphics2D g2, Rectangle2D dataArea, 
                               XYPlot plot, ValueAxis domainAxis, 
                               ValueAxis rangeAxis, XYDataset dataset, 
                               int series, int item) {
    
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
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    RectangleEdge location = plot.getRangeAxisEdge();
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
    double yy = rangeAxis.valueToJava2D(y, dataArea, location);
    PlotOrientation orientation = plot.getOrientation();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }
}