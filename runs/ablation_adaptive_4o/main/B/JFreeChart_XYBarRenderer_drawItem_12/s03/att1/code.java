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

    double value0 = getValue0(intervalDataset, series, item);
    double value1 = getValue1(intervalDataset, series, item);

    if (Double.isNaN(value0) || Double.isNaN(value1) || !isValueInRange(value0, value1, rangeAxis)) {
        return;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);

    if (Double.isNaN(startX) || Double.isNaN(endX) || !isValueInRange(startX, endX, domainAxis)) {
        return;
    }

    adjustAlignment(intervalDataset, series, item, startX, endX);

    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, location);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    left = applyMargin(left, translatedWidth);

    Rectangle2D bar = createBar(dataArea, plot.getOrientation(), bottom, top, left, translatedWidth);

    RectangleEdge barBase = calculateBarBase(plot.getOrientation(), value1, rangeAxis.isInverted());

    drawBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, getItemLabelGenerator(series, item), bar, value1 < 0.0);
    }

    updateCrosshair(crosshairState, dataset, series, item, domainAxis, rangeAxis, dataArea, location, plot);

    addEntity(state, bar, dataset, series, item);
}

private double getValue0(IntervalXYDataset dataset, int series, int item) {
    return this.useYInterval ? dataset.getStartYValue(series, item) : this.base;
}

private double getValue1(IntervalXYDataset dataset, int series, int item) {
    return this.useYInterval ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);
}

private boolean isValueInRange(double value0, double value1, ValueAxis axis) {
    return value0 <= value1 ? axis.getRange().intersects(value0, value1) : axis.getRange().intersects(value1, value0);
}

private void adjustAlignment(IntervalXYDataset dataset, int series, int item, double startX, double endX) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
}

private double applyMargin(double left, double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        left += cut / 2;
    }
    return left;
}

private Rectangle2D createBar(Rectangle2D dataArea, PlotOrientation orientation, double bottom, double top, double left, double width) {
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

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value1, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (value1 > 0.0) == inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (value1 > 0.0) != inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void updateCrosshair(CrosshairState crosshairState, XYDataset dataset, int series, int item,
                             ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
                             RectangleEdge location, XYPlot plot) {
    double x1 = (dataset.getStartXValue(series, item) + dataset.getEndXValue(series, item)) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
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