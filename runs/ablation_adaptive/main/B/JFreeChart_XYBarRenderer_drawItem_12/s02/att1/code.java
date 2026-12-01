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

    double[] translatedValues = translateValuesToJava2D(values, rangeAxis, dataArea, plot);
    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null) {
        return;
    }

    xValues = adjustXValuesForAlignment(xValues, intervalDataset, series, item);

    double[] translatedXValues = translateValuesToJava2D(xValues, domainAxis, dataArea, plot.getDomainAxisEdge());
    double translatedWidth = calculateTranslatedWidth(translatedXValues);

    Rectangle2D bar = calculateBar(translatedValues, translatedXValues, translatedWidth, dataArea, plot);

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, values[1]);

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, values[1] < 0.0);
    }

    updateCrosshairValues(crosshairState, xValues, dataset, series, item, domainAxis, rangeAxis, dataArea, plot);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}