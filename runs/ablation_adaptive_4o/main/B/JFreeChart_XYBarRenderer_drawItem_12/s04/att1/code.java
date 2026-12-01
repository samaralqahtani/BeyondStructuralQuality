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
    double[] yValues = calculateYValues(intervalDataset, series, item);
    if (yValues == null || !isRangeIntersecting(rangeAxis, yValues[0], yValues[1])) {
        return;
    }

    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null || !isRangeIntersecting(domainAxis, xValues[0], xValues[1])) {
        return;
    }

    adjustBarAlignment(intervalDataset, series, item, xValues);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double[] translatedX = translateXValues(domainAxis, dataArea, domainEdge, xValues);
    double[] translatedY = translateYValues(rangeAxis, dataArea, plot.getRangeAxisEdge(), yValues);

    Rectangle2D bar = createBarRectangle(plot, dataArea, translatedX, translatedY);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = determineBarBase(plot, rangeAxis, yValues[1]);
    drawBarShadow(g2, series, item, bar, barBase);
    drawBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, getItemLabelGenerator(series, item), bar, yValues[1] < 0.0);
    }

    updateCrosshair(crosshairState, dataset, series, item, domainAxis, rangeAxis, dataArea, domainEdge, plot);
    addEntityToCollection(state, bar, dataset, series, item);
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item) {
    double value0 = this.useYInterval ? dataset.getStartYValue(series, item) : this.base;
    double value1 = this.useYInterval ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);
    return (Double.isNaN(value0) || Double.isNaN(value1)) ? null : new double[]{value0, value1};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    return (Double.isNaN(startX) || Double.isNaN(endX)) ? null : new double[]{startX, endX};
}

private boolean isRangeIntersecting(ValueAxis axis, double value0, double value1) {
    return axis.getRange().intersects(Math.min(value0, value1), Math.max(value0, value1));
}

private void adjustBarAlignment(IntervalXYDataset dataset, int series, int item, double[] xValues) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = xValues[1] - xValues[0];
        xValues[0] = x - interval * this.barAlignmentFactor;
        xValues[1] = xValues[0] + interval;
    }
}

private double[] translateXValues(ValueAxis axis, Rectangle2D dataArea, RectangleEdge edge, double[] xValues) {
    double translatedStartX = axis.valueToJava2D(xValues[0], dataArea, edge);
    double translatedEndX = axis.valueToJava2D(xValues[1], dataArea, edge);
    return new double[]{translatedStartX, translatedEndX};
}

private double[] translateYValues(ValueAxis axis, Rectangle2D dataArea, RectangleEdge edge, double[] yValues) {
    double translatedValue0 = axis.valueToJava2D(yValues[0], dataArea, edge);
    double translatedValue1 = axis.valueToJava2D(yValues[1], dataArea, edge);
    return new double[]{Math.min(translatedValue0, translatedValue1), Math.max(translatedValue0, translatedValue1)};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, Rectangle2D dataArea, double[] translatedX, double[] translatedY) {
    double left = Math.min(translatedX[0], translatedX[1]);
    double width = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    if (getMargin() > 0.0) {
        double cut = width * getMargin();
        width -= cut;
        left += cut / 2;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        double bottom = Math.max(translatedY[0], dataArea.getMinX());
        double top = Math.min(translatedY[1], dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else if (orientation == PlotOrientation.VERTICAL) {
        double bottom = Math.max(translatedY[0], dataArea.getMinY());
        double top = Math.min(translatedY[1], dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
    return null;
}

private RectangleEdge determineBarBase(PlotOrientation orientation, ValueAxis rangeAxis, double value1) {
    boolean positive = value1 > 0.0;
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawBarShadow(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
}

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void updateCrosshair(CrosshairState crosshairState, XYDataset dataset, int series, int item,
                             ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
                             RectangleEdge domainEdge, XYPlot plot) {
    double x1 = (dataset.getStartXValue(series, item) + dataset.getEndXValue(series, item)) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, domainEdge);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());
}

private void addEntityToCollection(XYItemRendererState state, Rectangle2D bar, XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}