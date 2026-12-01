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
    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());

    // setup for collecting optional entity info...
    Shape entityArea = null;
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

    if (dataset instanceof OHLCDataset) {
        drawOHLCDataset(g2, dataArea, plot, domainAxis, rangeAxis, (OHLCDataset) dataset, series, item, orientation, location, itemPaint, entities);
    } else {
        drawNonOHLCDataset(g2, dataArea, plot, domainAxis, rangeAxis, dataset, series, item, orientation, location, entities);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private void drawOHLCDataset(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, PlotOrientation orientation, RectangleEdge location, Paint itemPaint, EntityCollection entities) {
    drawHighLow(g2, dataArea, rangeAxis, hld, series, item, orientation, location);
    if (getDrawOpenTicks()) {
        drawOpenTicks(g2, dataArea, rangeAxis, hld, series, item, orientation, location, itemPaint);
    }
    if (getDrawCloseTicks()) {
        drawCloseTicks(g2, dataArea, rangeAxis, hld, series, item, orientation, location, itemPaint);
    }
}

private void drawNonOHLCDataset(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, PlotOrientation orientation, RectangleEdge location, EntityCollection entities) {
    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double y = dataset.getYValue(series, item);
        if (!Double.isNaN(x0) && !Double.isNaN(y0) && !Double.isNaN(y)) {
            double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
            double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
            double yy = rangeAxis.valueToJava2D(y, dataArea, location);
            drawLine(g2, xx0, yy0, yy, orientation);
        }
    }
}

private void drawHighLow(Graphics2D g2, Rectangle2D dataArea, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, PlotOrientation orientation, RectangleEdge location) {
    double yHigh = hld.getHighValue(series, item);
    double yLow = hld.getLowValue(series, item);
    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
        drawLine(g2, yyLow, yyHigh, orientation);
    }
}

private void drawOpenTicks(Graphics2D g2, Rectangle2D dataArea, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, PlotOrientation orientation, RectangleEdge location, Paint itemPaint) {
    double yOpen = hld.getOpenValue(series, item);
    if (!Double.isNaN(yOpen)) {
        double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
        if (this.openTickPaint != null) {
            g2.setPaint(this.openTickPaint);
        } else {
            g2.setPaint(itemPaint);
        }
        drawLine(g2, yyOpen, orientation, getTickLength(), domainAxis.isInverted());
    }
}

private void drawCloseTicks(Graphics2D g2, Rectangle2D dataArea, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, PlotOrientation orientation, RectangleEdge location, Paint itemPaint) {
    double yClose = hld.getCloseValue(series, item);
    if (!Double.isNaN(yClose)) {
        double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
        if (this.closeTickPaint != null) {
            g2.setPaint(this.closeTickPaint);
        } else {
            g2.setPaint(itemPaint);
        }
        drawLine(g2, yyClose, orientation, -getTickLength(), domainAxis.isInverted());
    }
}

private void drawLine(Graphics2D g2, double start, double end, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(start, end, start, end));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(end, start, end, start));
    }
}

private void drawLine(Graphics2D g2, double start, double end, double delta, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(start, end + delta, start, end));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(end - delta, start, end, start));
    }
}