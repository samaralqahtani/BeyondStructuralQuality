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

    double total = calculateTotal(dataset, item);
    value = adjustValueForRendering(value, total);

    double positiveBase = 0.0;
    double negativeBase = 0.0;
    positiveBase = calculateBase(dataset, series, item, total, positiveBase, true);
    negativeBase = calculateBase(dataset, series, item, total, negativeBase, false);

    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    translatedBase = calculateTranslatedBase(rangeAxis, dataArea, edgeR, value, positiveBase, negativeBase);
    translatedValue = calculateTranslatedValue(rangeAxis, dataArea, edgeR, value, positiveBase, negativeBase);

    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return;
    }
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, edgeD);

    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return;
    }
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, edgeD);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    translatedWidth = adjustTranslatedWidth(translatedWidth);
    translatedStartX = adjustTranslatedStartX(translatedStartX, translatedWidth);

    Rectangle2D bar = calculateBar(plot, translatedBase, translatedValue, translatedEndX, translatedWidth, translatedHeight);
    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value);

    drawBar(g2, series, item, bar, barBase, info, dataset, pass);
}