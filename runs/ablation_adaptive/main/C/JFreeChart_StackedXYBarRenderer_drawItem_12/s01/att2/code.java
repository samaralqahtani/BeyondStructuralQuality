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

    drawBar(g2, series, item, info, dataset, bar, calculateBarBase(plot, value, rangeAxis), pass);
}

private void validateDataset(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        throw new IllegalArgumentException("Dataset has wrong type");
    }
}

private double getYValue(IntervalXYDataset intervalDataset, int series, int item) {
    return intervalDataset.getYValue(series, item);
}

private double calculateTotal(XYDataset dataset, int item, double value) {
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
        value = value / total;
    }
    return total;
}

private double calculateBase(XYDataset dataset, int series, int item, double total, boolean positive) {
    double base = 0.0;
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v) && ((v > 0) == positive)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            base += v;
        }
    }
    return base;
}

private double calculateTranslatedBase(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double positiveBase, double negativeBase) {
    return value > 0.0 ? rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR) : rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
}

private double calculateTranslatedValue(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double positiveBase, double negativeBase) {
    return value > 0.0 ? rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR) : rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
}

private double getTranslatedX(double x, ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edgeD) {
    if (Double.isNaN(x)) {
        return 0;
    }
    return domainAxis.valueToJava2D(x, dataArea, edgeD);
}

private double calculateTranslatedWidth(double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
    }
    return translatedWidth;
}

private Rectangle2D calculateBar(XYPlot plot, double value, ValueAxis rangeAxis, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth, double translatedHeight) {
    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedStartX, translatedHeight, translatedWidth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(translatedStartX, Math.min(translatedBase, translatedValue), translatedWidth, translatedHeight);
    }
    return bar;
}

private RectangleEdge calculateBarBase(XYPlot plot, double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        barBase = positive && inverted || !positive && !inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        barBase = positive && !inverted || !positive && inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
    return barBase;
}

private void drawBar(Graphics2D g2, int series, int item, PlotRenderingInfo info, XYDataset dataset, Rectangle2D bar, RectangleEdge barBase, int pass) {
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