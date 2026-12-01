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
    double[] values = getValues(intervalDataset, series, item);
    if (values == null) {
        return;
    }

    double[] translatedValues = getTranslatedValues(rangeAxis, dataArea, plot, values);
    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);

    if (Double.isNaN(startX) || Double.isNaN(endX) || !isIntersecting(domainAxis, startX, endX)) {
        return;
    }

    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = intervalDataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }

    RectangleEdge location = plot.getDomainAxisEdge();
    double[] translatedStartEndX = getTranslatedStartEndX(domainAxis, dataArea, location, startX, endX);
    double translatedWidth = Math.max(1, Math.abs(translatedStartEndX[1] - translatedStartEndX[0]));

    Rectangle2D bar = getBar(plot, dataArea, translatedValues, translatedStartEndX, translatedWidth);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = getBarBase(plot, rangeAxis, values[1]);
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, values[1] < 0.0);
    }

    updateCrosshairValues(crosshairState, dataset, series, item, dataArea, domainAxis, rangeAxis, plot, startX, endX);
    addEntityToCollection(state, bar, dataset, series, item);
}