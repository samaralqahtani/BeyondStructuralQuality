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
    if (yValues == null) {
        return;
    }

    double[] translatedYValues = translateValues(rangeAxis, dataArea, plot.getRangeAxisEdge(), yValues[0], yValues[1]);
    double bottom = Math.min(translatedYValues[0], translatedYValues[1]);
    double top = Math.max(translatedYValues[0], translatedYValues[1]);

    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null) {
        return;
    }

    RectangleEdge location = plot.getDomainAxisEdge();
    double[] translatedXValues = translateValues(domainAxis, dataArea, location, xValues[0], xValues[1]);

    double translatedWidth = Math.max(1, Math.abs(translatedXValues[1] - translatedXValues[0]));
    double left = Math.min(translatedXValues[0], translatedXValues[1]);
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    Rectangle2D bar = createBar(plot, dataArea, bottom, top, left, translatedWidth);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, yValues[1]);
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, yValues[1] < 0.0);
    }

    updateCrosshairValues(crosshairState, plot, domainAxis, rangeAxis, dataArea, xValues, dataset, series, item);
    addEntityToCollection(state, bar, dataset, series, item);
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item) {
    double value0;
    double value1;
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
    return new double[]{value0, value1};
}

private double[] translateValues(ValueAxis axis, Rectangle2D dataArea, RectangleEdge edge, double value0, double value1) {
    double translatedValue0 = axis.valueToJava2D(value0, dataArea, edge);
    double translatedValue1 = axis.valueToJava2D(value1, dataArea, edge);
    return new double[]{translatedValue0, translatedValue1};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    return new double[]{startX, endX};
}

private Rectangle2D createBar(XYPlot plot, Rectangle2D dataArea, double bottom, double top, double left, double translatedWidth) {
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

private void updateCrosshairValues(CrosshairState crosshairState, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, double[] xValues, XYDataset dataset, int series, int item) {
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