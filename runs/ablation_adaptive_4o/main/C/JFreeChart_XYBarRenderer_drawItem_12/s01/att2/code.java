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

    double[] yValues = calculateYValues(intervalDataset, series, item, rangeAxis, dataArea, plot);
    if (yValues == null) {
        return;
    }

    double[] xValues = calculateXValues(intervalDataset, series, item, domainAxis);
    if (xValues == null) {
        return;
    }

    adjustBarAlignment(intervalDataset, series, item, xValues);

    Rectangle2D bar = createBarRectangle(plot, dataArea, yValues, xValues, domainAxis);

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, yValues[1]);
    drawBarShadowAndBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, yValues[1] < 0.0);
    }

    updateCrosshair(crosshairState, domainAxis, rangeAxis, plot, dataArea, xValues, dataset, series, item);

    addEntityToCollection(state, bar, dataset, series, item);
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double value0 = this.useYInterval ? dataset.getStartYValue(series, item) : this.base;
    double value1 = this.useYInterval ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);

    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return null;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    if (!rangeAxis.getRange().intersects(value0, value1)) {
        return null;
    }

    return new double[]{bottom, top};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item, ValueAxis domainAxis) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);

    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return null;
    }

    if (!domainAxis.getRange().intersects(startX, endX)) {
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

private Rectangle2D createBarRectangle(XYPlot plot, Rectangle2D dataArea, double[] yValues, double[] xValues, ValueAxis domainAxis) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, domainEdge);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        left += cut / 2;
    }

    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(yValues[0], left, yValues[1] - yValues[0], translatedWidth);
    } else {
        return new Rectangle2D.Double(left, yValues[0], translatedWidth, yValues[1] - yValues[0]);
    }
}

private RectangleEdge calculateBarBase(XYPlot plot, ValueAxis rangeAxis, double value1) {
    boolean positive = value1 > 0.0;
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawBarShadowAndBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void updateCrosshair(CrosshairState crosshairState, ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot,
                             Rectangle2D dataArea, double[] xValues, XYDataset dataset, int series, int item) {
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