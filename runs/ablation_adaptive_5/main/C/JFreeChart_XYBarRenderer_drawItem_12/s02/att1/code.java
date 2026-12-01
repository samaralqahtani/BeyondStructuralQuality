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

    if (!getItemVisible(series, item)) {
        return;
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double[] yValues = getYValues(intervalDataset, series, item);
    if (!isIntervalVisible(rangeAxis, yValues[0], yValues[1])) {
        return;
    }

    double[] xValues = getXValues(intervalDataset, series, item);
    if (!isIntervalVisible(domainAxis, xValues[0], xValues[1])) {
        return;
    }

    alignInterval(intervalDataset, series, item, xValues);

    Rectangle2D bar = createBar(dataArea, plot, domainAxis, rangeAxis,
            xValues, yValues);
    RectangleEdge barBase = getBarBase(plot.getOrientation(),
            rangeAxis.isInverted(), yValues[1] > 0.0);

    paintBar(g2, series, item, bar, barBase);
    drawLabel(g2, dataset, series, item, plot, bar, yValues[1]);
    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, dataArea,
            dataset, series, item, xValues);
    addItemEntity(state, bar, dataset, series, item);
}

private double[] getYValues(IntervalXYDataset dataset, int series, int item) {
    if (this.useYInterval) {
        return new double[] {
            dataset.getStartYValue(series, item),
            dataset.getEndYValue(series, item)
        };
    }
    return new double[] {
        this.base,
        dataset.getYValue(series, item)
    };
}

private double[] getXValues(IntervalXYDataset dataset, int series, int item) {
    return new double[] {
        dataset.getStartXValue(series, item),
        dataset.getEndXValue(series, item)
    };
}

private boolean isIntervalVisible(ValueAxis axis,
                                  double first,
                                  double second) {
    if (Double.isNaN(first) || Double.isNaN(second)) {
        return false;
    }
    return axis.getRange().intersects(Math.min(first, second),
            Math.max(first, second));
}

private void alignInterval(IntervalXYDataset dataset,
                           int series,
                           int item,
                           double[] xValues) {
    if (this.barAlignmentFactor < 0.0
            || this.barAlignmentFactor > 1.0) {
        return;
    }

    double interval = xValues[1] - xValues[0];
    double x = dataset.getXValue(series, item);
    xValues[0] = x - interval * this.barAlignmentFactor;
    xValues[1] = xValues[0] + interval;
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              double[] xValues,
                              double[] yValues) {

    double translatedValue0 = rangeAxis.valueToJava2D(yValues[0], dataArea,
            plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(yValues[1], dataArea,
            plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea,
            domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea,
            domainEdge);
    double width = Math.max(1.0,
            Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    if (getMargin() > 0.0) {
        double cut = width * getMargin();
        width -= cut;
        left += cut / 2.0;
    }

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    }

    bottom = Math.max(bottom, dataArea.getMinY());
    top = Math.min(top, dataArea.getMaxY());
    return new Rectangle2D.Double(left, bottom, width, top - bottom);
}

private RectangleEdge getBarBase(PlotOrientation orientation,
                                 boolean inverted,
                                 boolean positive) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            return RectangleEdge.RIGHT;
        }
        return RectangleEdge.LEFT;
    }

    if ((positive && !inverted) || (!positive && inverted)) {
        return RectangleEdge.BOTTOM;
    }
    return RectangleEdge.TOP;
}

private void paintBar(Graphics2D g2,
                      int series,
                      int item,
                      Rectangle2D bar,
                      RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
                !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void drawLabel(Graphics2D g2,
                       XYDataset dataset,
                       int series,
                       int item,
                       XYPlot plot,
                       Rectangle2D bar,
                       double value) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar,
            value < 0.0);
}

private void updateCrosshair(CrosshairState crosshairState,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             Rectangle2D dataArea,
                             XYDataset dataset,
                             int series,
                             int item,
                             double[] xValues) {

    double x = (xValues[0] + xValues[1]) / 2.0;
    double y = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(x, dataArea,
            plot.getDomainAxisEdge());
    double translatedY = rangeAxis.valueToJava2D(y, dataArea,
            plot.getRangeAxisEdge());

    updateCrosshairValues(crosshairState, x, y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX, translatedY, plot.getOrientation());
}

private void addItemEntity(XYItemRendererState state,
                           Rectangle2D bar,
                           XYDataset dataset,
                           int series,
                           int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}