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
        return; // x value is not within the axis range
    }
    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());

    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    setupGraphics(g2, series, item);

    if (dataset instanceof OHLCDataset) {
        drawOHLCDataset(g2, (OHLCDataset) dataset, series, item, xx, dataArea, rangeAxis, location, orientation);
    } else {
        drawLineConnectingPoints(g2, dataset, series, item, xx, dataArea, domainAxis, rangeAxis, location, orientation);
    }

    if (entities != null) {
        addEntity(entities, null, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);
}

private void drawOHLCDataset(Graphics2D g2, OHLCDataset dataset, int series, int item, double xx,
                             Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location,
                             PlotOrientation orientation) {
    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);

    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        drawHighLowLine(g2, xx, yHigh, yLow, dataArea, rangeAxis, location, orientation);
    }

    double delta = getTickLength() * (domainAxis.isInverted() ? -1 : 1);

    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataset, series, item, xx, delta, dataArea, rangeAxis, location, orientation);
    }

    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataset, series, item, xx, delta, dataArea, rangeAxis, location, orientation);
    }
}

private void drawHighLowLine(Graphics2D g2, double xx, double yHigh, double yLow,
                             Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location,
                             PlotOrientation orientation) {
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
    }
}

private void drawOpenTick(Graphics2D g2, OHLCDataset dataset, int series, int item, double xx, double delta,
                          Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location,
                          PlotOrientation orientation) {
    double yOpen = dataset.getOpenValue(series, item);
    if (!Double.isNaN(yOpen)) {
        double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
        g2.setPaint(this.openTickPaint != null ? this.openTickPaint : g2.getPaint());

        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
        } else if (orientation == PlotOrientation.VERTICAL) {
            g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
        }
    }
}

private void drawCloseTick(Graphics2D g2, OHLCDataset dataset, int series, int item, double xx, double delta,
                           Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location,
                           PlotOrientation orientation) {
    double yClose = dataset.getCloseValue(series, item);
    if (!Double.isNaN(yClose)) {
        double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
        g2.setPaint(this.closeTickPaint != null ? this.closeTickPaint : g2.getPaint());

        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
        } else if (orientation == PlotOrientation.VERTICAL) {
            g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
        }
    }
}

private void drawLineConnectingPoints(Graphics2D g2, XYDataset dataset, int series, int item, double xx,
                                      Rectangle2D dataArea, ValueAxis domainAxis, ValueAxis rangeAxis,
                                      RectangleEdge location, PlotOrientation orientation) {
    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double y = dataset.getYValue(series, item);

        if (!Double.isNaN(x0) && !Double.isNaN(y0) && !Double.isNaN(y)) {
            double xx0 = domainAxis.valueToJava2D(x0, dataArea, domainAxis.getEdge());
            double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
            double yy = rangeAxis.valueToJava2D(y, dataArea, location);

            if (orientation == PlotOrientation.HORIZONTAL) {
                g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
            } else if (orientation == PlotOrientation.VERTICAL) {
                g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
            }
        }
    }
}