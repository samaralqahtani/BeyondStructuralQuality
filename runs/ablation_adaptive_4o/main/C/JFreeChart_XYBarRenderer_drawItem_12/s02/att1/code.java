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

    // Calculate Y values
    double[] yValues = calculateYValues(intervalDataset, series, item);
    if (yValues == null || !rangeAxis.getRange().intersects(yValues[0], yValues[1])) {
        return;
    }

    // Calculate X values
    double[] xValues = calculateXValues(intervalDataset, series, item, domainAxis);
    if (xValues == null) {
        return;
    }

    // Adjust alignment if necessary
    adjustBarAlignment(intervalDataset, series, item, xValues);

    // Translate data to Java2D space
    double[] translatedY = translateYValues(rangeAxis, dataArea, plot, yValues);
    double[] translatedX = translateXValues(domainAxis, dataArea, plot, xValues);

    // Apply margin to bar width
    double[] barDimensions = calculateBarDimensions(translatedX, translatedY, dataArea, plot.getOrientation());
    if (barDimensions == null) {
        return;
    }

    Rectangle2D bar = createBarRectangle(barDimensions, plot.getOrientation());

    // Determine bar base
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), rangeAxis.isInverted(), yValues[1]);

    // Draw bar shadow and bar
    drawBar(g2, series, item, bar, barBase);

    // Draw item label if visible
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, getItemLabelGenerator(series, item), bar, yValues[1] < 0.0);
    }

    // Update crosshair values
    updateCrosshair(crosshairState, domainAxis, rangeAxis, dataArea, plot, xValues, yValues);

    // Add entity for interaction
    addEntity(state, bar, dataset, series, item);
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item) {
    double value0 = this.useYInterval ? dataset.getStartYValue(series, item) : this.base;
    double value1 = this.useYInterval ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);
    return (Double.isNaN(value0) || Double.isNaN(value1)) ? null : new double[]{value0, value1};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item, ValueAxis domainAxis) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX) || !domainAxis.getRange().intersects(startX, endX)) {
        return null;
    }
    return new double[]{startX, endX};
}

private void adjustBarAlignment(IntervalXYDataset dataset, int series, int item, double[] xValues) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = xValues[1] - xValues[0];
        xValues[0] = x - interval * this.barAlignmentFactor;
        xValues[1] = xValues[0] + interval;
    }
}

private double[] translateYValues(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double[] yValues) {
    double translatedValue0 = rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge());
    return new double[]{Math.min(translatedValue0, translatedValue1), Math.max(translatedValue0, translatedValue1)};
}

private double[] translateXValues(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, double[] xValues) {
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, location);
    return new double[]{translatedStartX, translatedEndX};
}

private double[] calculateBarDimensions(double[] translatedX, double[] translatedY, Rectangle2D dataArea, PlotOrientation orientation) {
    double left = Math.min(translatedX[0], translatedX[1]);
    double width = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    if (getMargin() > 0.0) {
        double cut = width * getMargin();
        width -= cut;
        left += cut / 2;
    }

    double bottom = Math.max(translatedY[0], dataArea.getMinY());
    double top = Math.min(translatedY[1], dataArea.getMaxY());

    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(translatedY[0], dataArea.getMinX());
        top = Math.min(translatedY[1], dataArea.getMaxX());
    }

    return (top <= bottom || width <= 0) ? null : new double[]{left, bottom, width, top - bottom};
}

private Rectangle2D createBarRectangle(double[] dimensions, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(dimensions[1], dimensions[0], dimensions[3], dimensions[2]);
    } else {
        return new Rectangle2D.Double(dimensions[0], dimensions[1], dimensions[2], dimensions[3]);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean inverted, double value1) {
    boolean positive = value1 > 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void updateCrosshair(CrosshairState crosshairState, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double[] xValues, double[] yValues) {
    double x1 = (xValues[0] + xValues[1]) / 2.0;
    double y1 = yValues[1];
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());
}

private void addEntity(XYItemRendererState state, Rectangle2D bar, XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}