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

    double[] translatedX = translateXValues(domainAxis, dataArea, plot, xValues);
    double[] translatedY = translateYValues(rangeAxis, dataArea, plot, yValues);

    Rectangle2D bar = createBarRectangle(dataArea, plot, translatedX, translatedY);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = determineBarBase(plot, rangeAxis, yValues[1]);
    drawBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, bar, yValues[1]);
    }

    updateCrosshair(crosshairState, domainAxis, rangeAxis, plot, xValues, dataset, series, item, dataArea);

    addEntityToCollection(state, bar, dataset, series, item);
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item) {
    double value0, value1;
    if (this.useYInterval) {
        value0 = dataset.getStartYValue(series, item);
        value1 = dataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = dataset.getYValue(series, item);
    }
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

private double[] translateXValues(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, double[] xValues) {
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, location);
    return new double[]{translatedStartX, translatedEndX};
}

private double[] translateYValues(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double[] yValues) {
    double translatedValue0 = rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge());
    return new double[]{translatedValue0, translatedValue1};
}

private Rectangle2D createBarRectangle(Rectangle2D dataArea, XYPlot plot, double[] translatedX, double[] translatedY) {
    double left = Math.min(translatedX[0], translatedX[1]);
    double width = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    if (getMargin() > 0.0) {
        double cut = width * getMargin();
        width -= cut;
        left += cut / 2;
    }

    double bottom = Math.min(translatedY[0], translatedY[1]);
    double top = Math.max(translatedY[0], translatedY[1]);

    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
    return null;
}

private RectangleEdge determineBarBase(XYPlot plot, ValueAxis rangeAxis, double value1) {
    boolean positive = value1 > 0.0;
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void drawItemLabel(Graphics2D g2, XYDataset dataset, int series, int item, XYPlot plot, Rectangle2D bar, double value) {
    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
}

private void updateCrosshair(CrosshairState crosshairState, ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot, double[] xValues, XYDataset dataset, int series, int item, Rectangle2D dataArea) {
    double x1 = (xValues[0] + xValues[1]) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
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