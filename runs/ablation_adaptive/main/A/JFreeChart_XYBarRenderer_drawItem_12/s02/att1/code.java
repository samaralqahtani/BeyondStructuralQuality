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

    double[] translatedValues = getTranslatedValues(rangeAxis, dataArea, plot, values[0], values[1]);
    double bottom = Math.min(translatedValues[0], translatedValues[1]);
    double top = Math.max(translatedValues[0], translatedValues[1]);

    double[] xValues = getXValues(intervalDataset, series, item);
    if (xValues == null) {
        return;
    }

    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        adjustAlignment(intervalDataset, series, item, xValues);
    }

    RectangleEdge location = plot.getDomainAxisEdge();
    double[] translatedXValues = getTranslatedXValues(domainAxis, dataArea, location, xValues[0], xValues[1]);

    double translatedWidth = Math.max(1, Math.abs(translatedXValues[1] - translatedXValues[0]));
    double left = Math.min(translatedXValues[0], translatedXValues[1]);
    if (getMargin() > 0.0) {
        adjustMargin(translatedWidth, left);
    }

    Rectangle2D bar = getBar(plot, dataArea, bottom, top, left, translatedWidth);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = getBarBase(plot, rangeAxis, values[1]);
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, bar, values[1]);
    }

    updateCrosshair(plot, crosshairState, domainAxis, rangeAxis, dataArea, location, xValues, dataset, series, item);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}