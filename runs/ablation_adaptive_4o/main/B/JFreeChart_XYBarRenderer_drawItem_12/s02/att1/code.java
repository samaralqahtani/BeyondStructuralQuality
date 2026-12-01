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

    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX) || !isValueInRange(startX, endX, domainAxis)) {
        return;
    }

    adjustBarAlignment(intervalDataset, series, item, startX, endX);

    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, location);
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        left += cut / 2;
    }

    Rectangle2D bar = createBar(plot.getOrientation(), dataArea, left, translatedWidth, value0, value1, rangeAxis);

    RectangleEdge barBase = calculateBarBase(plot.getOrientation(), value1, rangeAxis.isInverted());
    drawBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, getItemLabelGenerator(series, item), bar, value1 < 0.0);
    }

    updateCrosshair(crosshairState, domainAxis, rangeAxis, plot, dataArea, startX, endX, dataset, series, item);

    addEntity(state, bar, dataset, series, item);
}

private double getValue0(IntervalXYDataset dataset, int series, int item) {
    return this.useYInterval ? dataset.getStartYValue(series, item) : this.base;
}

private double getValue1(IntervalXYDataset dataset, int series, int item) {
    return this.useYInterval ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);
}

private boolean isValueInRange(double value0, double value1, ValueAxis axis) {
    return axis.getRange().intersects(Math.min(value0, value1), Math.max(value0, value1));
}

private void adjustBarAlignment(IntervalXYDataset dataset, int series, int item, double startX, double endX) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
}

private Rectangle2D createBar(PlotOrientation orientation, Rectangle2D dataArea, double left, double width, double value0, double value1, ValueAxis rangeAxis) {
    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, RectangleEdge.LEFT);
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, RectangleEdge.LEFT);
    double bottom = Math.max(Math.min(translatedValue0, translatedValue1), dataArea.getMinY());
    double top = Math.min(Math.max(translatedValue0, translatedValue1), dataArea.getMaxY());

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else {
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (value > 0.0) == inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (value > 0.0) != inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void updateCrosshair(CrosshairState crosshairState, ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot, Rectangle2D dataArea, double startX, double endX, XYDataset dataset, int series, int item) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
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