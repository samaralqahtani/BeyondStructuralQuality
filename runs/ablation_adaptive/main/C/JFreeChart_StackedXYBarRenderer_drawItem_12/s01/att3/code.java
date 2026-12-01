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

    validateDataset(dataset);

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double value = getYValue(intervalDataset, series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotal(dataset, item, value);
    double positiveBase = calculateBase(dataset, series, item, total, true);
    double negativeBase = calculateBase(dataset, series, item, total, false);

    double translatedBase = calculateTranslatedBase(value, rangeAxis, dataArea, plot.getRangeAxisEdge(), positiveBase, negativeBase);
    double translatedValue = calculateTranslatedValue(value, rangeAxis, dataArea, plot.getRangeAxisEdge(), positiveBase, negativeBase);

    double translatedStartX = getTranslatedX(intervalDataset.getStartXValue(series, item), domainAxis, dataArea, plot.getDomainAxisEdge());
    double translatedEndX = getTranslatedX(intervalDataset.getEndXValue(series, item), domainAxis, dataArea, plot.getDomainAxisEdge());

    double translatedWidth = calculateTranslatedWidth(Math.max(1, Math.abs(translatedEndX - translatedStartX)));
    double translatedHeight = Math.abs(translatedValue - translatedBase);

    Rectangle2D bar = calculateBar(plot, value, rangeAxis, translatedBase, translatedValue, translatedStartX, translatedWidth, translatedHeight);

    drawBar(g2, series, item, info, dataset, bar, calculateBarBase(plot, value, rangeAxis), pass, value);
}

private void drawBar(Graphics2D g2, int series, int item, PlotRenderingInfo info, XYDataset dataset, Rectangle2D bar, RectangleEdge barBase, int pass, double value) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
            }
        }
    } else if (pass == 2 && isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}