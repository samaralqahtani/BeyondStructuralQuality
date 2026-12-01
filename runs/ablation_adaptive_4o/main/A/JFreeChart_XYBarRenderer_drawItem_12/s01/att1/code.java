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
    if (yValues == null || !rangeAxis.getRange().intersects(yValues[0], yValues[1])) {
        return;
    }

    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null || !domainAxis.getRange().intersects(xValues[0], xValues[1])) {
        return;
    }

    adjustForBarAlignment(intervalDataset, series, item, xValues);

    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, plot.getDomainAxisEdge());
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, plot.getDomainAxisEdge());
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        left += cut / 2;
    }

    Rectangle2D bar = createBarRectangle(plot, dataArea, yValues, left, translatedWidth);

    RectangleEdge barBase = determineBarBase(plot, rangeAxis, yValues[1]);
    paintBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, getItemLabelGenerator(series, item), bar, yValues[1] < 0.0);
    }

    updateCrosshair(crosshairState, dataset, series, item, domainAxis, rangeAxis, dataArea, plot, xValues);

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
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return null;
    }
    return new double[]{Math.min(value0, value1), Math.max(value0, value1)};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return null;
    }
    return new double[]{Math.min(startX, endX), Math.max(startX, endX)};
}

private void adjustForBarAlignment(IntervalXYDataset dataset, int series, int item, double[] xValues) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = xValues[1] - xValues[0];
        xValues[0] = x - interval * this.barAlignmentFactor;
        xValues[1] = xValues[0] + interval;
    }
}

private Rectangle2D createBarRectangle(XYPlot plot, Rectangle2D dataArea, double[] yValues, double left, double width) {
    PlotOrientation orientation = plot.getOrientation();
    double bottom = rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge());
    double top = rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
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

private void paintBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void updateCrosshair(CrosshairState crosshairState, XYDataset dataset, int series, int item,
                             ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double[] xValues) {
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