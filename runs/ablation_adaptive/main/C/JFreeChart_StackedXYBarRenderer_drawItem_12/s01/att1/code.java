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
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    positiveBase = calculatePositiveBase(dataset, series, item, total, positiveBase);
    negativeBase = calculateNegativeBase(dataset, series, item, total, negativeBase);

    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    translatedBase = calculateTranslatedBase(value, rangeAxis, dataArea, edgeR, positiveBase, negativeBase);
    translatedValue = calculateTranslatedValue(value, rangeAxis, dataArea, edgeR, positiveBase, negativeBase);

    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double startX = intervalDataset.getStartXValue(series, item);
    double translatedStartX = getTranslatedStartX(startX, domainAxis, dataArea, edgeD);

    double endX = intervalDataset.getEndXValue(series, item);
    double translatedEndX = getTranslatedEndX(endX, domainAxis, dataArea, edgeD);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    translatedWidth = calculateTranslatedWidth(translatedWidth);

    Rectangle2D bar = calculateBar(plot, value, rangeAxis, translatedBase, translatedValue, translatedStartX, translatedWidth, translatedHeight);

    RectangleEdge barBase = calculateBarBase(plot, value, rangeAxis);

    drawBar(g2, series, item, info, dataset, bar, barBase, pass);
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

private double calculatePositiveBase(XYDataset dataset, int series, int item, double total, double positiveBase) {
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v > 0) {
                positiveBase = positiveBase + v;
            }
        }
    }
    return positiveBase;
}

private double calculateNegativeBase(XYDataset dataset, int series, int item, double total, double negativeBase) {
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v <= 0) {
                negativeBase = negativeBase + v;
            }
        }
    }
    return negativeBase;
}

private double calculateTranslatedBase(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double positiveBase, double negativeBase) {
    return value > 0.0 ? rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR) : rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
}

private double calculateTranslatedValue(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double positiveBase, double negativeBase) {
    return value > 0.0 ? rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR) : rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
}

private double getTranslatedStartX(double startX, ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edgeD) {
    if (Double.isNaN(startX)) {
        return 0;
    }
    return domainAxis.valueToJava2D(startX, dataArea, edgeD);
}

private double getTranslatedEndX(double endX, ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edgeD) {
    if (Double.isNaN(endX)) {
        return 0;
    }
    return domainAxis.valueToJava2D(endX, dataArea, edgeD);
}

private double calculateTranslatedWidth(double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        translatedStartX = translatedStartX + cut / 2;
    }
    return translatedWidth;
}

private Rectangle2D calculateBar(XYPlot plot, double value, ValueAxis rangeAxis, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth, double translatedHeight) {
    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedEndX, translatedHeight, translatedWidth);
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
    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
            }
        }
    } else if (pass == 2) {
        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
        }
    }
}