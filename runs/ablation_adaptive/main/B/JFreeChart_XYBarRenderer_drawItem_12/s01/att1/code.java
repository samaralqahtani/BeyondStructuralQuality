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

    double[] values = calculateValues(intervalDataset, series, item);
    if (values == null) {
        return;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(values[0], dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(values[1], dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null) {
        return;
    }

    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, location);
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    Rectangle2D bar = createRectangle2D(dataArea, plot, bottom, top, left, translatedWidth);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, values[1]);
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, values[1] < 0.0);
    }

    updateCrosshairValues(crosshairState, xValues, dataset, series, item, dataArea, plot, location, rangeAxis);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private double[] calculateValues(IntervalXYDataset intervalDataset, int series, int item) {
    double value0;
    double value1;
    if (this.useYInterval) {
        value0 = intervalDataset.getStartYValue(series, item);
        value1 = intervalDataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = intervalDataset.getYValue(series, item);
    }
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return null;
    }
    return new double[]{value0, value1};
}

private double[] calculateXValues(IntervalXYDataset intervalDataset, int series, int item) {
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = intervalDataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
    return new double[]{startX, endX};
}

private Rectangle2D createRectangle2D(Rectangle2D dataArea, XYPlot plot, double bottom, double top, double left, double translatedWidth) {
    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        bar = new Rectangle2D.Double(bottom, left, top - bottom, translatedWidth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        bar = new Rectangle2D.Double(left, bottom, translatedWidth, top - bottom);
    }
    return bar;
}

private RectangleEdge calculateBarBase(XYPlot plot, ValueAxis rangeAxis, double value1) {
    boolean positive = (value1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }
    return barBase;
}

private void updateCrosshairValues(CrosshairState crosshairState, double[] xValues, XYDataset dataset, int series, int item, Rectangle2D dataArea, XYPlot plot, RectangleEdge location, ValueAxis rangeAxis) {
    double x1 = (xValues[0] + xValues[1]) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = rangeAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(rangeAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());
}