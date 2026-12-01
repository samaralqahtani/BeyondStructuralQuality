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

    double[] translatedValues = translateValues(rangeAxis, dataArea, plot, values[0], values[1]);
    double bottom = Math.min(translatedValues[0], translatedValues[1]);
    double top = Math.max(translatedValues[0], translatedValues[1]);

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

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, values[1]);
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, values[1] < 0.0);
    }

    updateCrosshairValues(crosshairState, plot, domainAxis, rangeAxis, dataArea, xValues, dataset, series, item);
    addEntityToCollection(state, bar, dataset, series, item);
}