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
    double translatedStartX = getTranslatedStartX(domainAxis, dataArea, edgeD, startX);

    double endX = intervalDataset.getEndXValue(series, item);
    double translatedEndX = getTranslatedEndX(domainAxis, dataArea, edgeD, endX);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    translatedWidth = calculateTranslatedWidth(translatedWidth);

    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    bar = calculateBar(orientation, translatedBase, translatedValue, translatedEndX, translatedWidth, translatedHeight);

    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    barBase = calculateBarBase(orientation, positive, inverted);

    if (pass == 0) {
        drawBarShadow(g2, series, item, bar, barBase);
    } else if (pass == 1) {
        drawBar(g2, series, item, bar, barBase);
        addEntity(info, bar, dataset, series, item);
    } else if (pass == 2) {
        drawItemLabel(g2, dataset, series, item, plot, bar, value);
    }
}