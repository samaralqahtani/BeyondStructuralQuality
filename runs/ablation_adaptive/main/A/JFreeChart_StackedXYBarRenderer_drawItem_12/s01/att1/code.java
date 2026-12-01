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
    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotal(dataset, item, value);
    double[] baseValues = calculateBaseValues(dataset, series, item, total);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    double[] translatedValues = calculateTranslatedValues(value, positiveBase, negativeBase, dataArea, rangeAxis, plot);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double[] translatedStartEndX = calculateTranslatedStartEndX(intervalDataset, series, item, dataArea, domainAxis, plot);
    double translatedStartX = translatedStartEndX[0];
    double translatedEndX = translatedStartEndX[1];

    double[] translatedWidthHeight = calculateTranslatedWidthHeight(translatedStartX, translatedEndX, translatedBase, translatedValue);
    double translatedWidth = translatedWidthHeight[0];
    double translatedHeight = translatedWidthHeight[1];

    Rectangle2D bar = createBar(plot, translatedBase, translatedValue, translatedEndX, translatedStartX, translatedWidth, translatedHeight);
    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value);

    drawBar(g2, series, item, bar, barBase, info, dataset, pass);
}

private void validateDataset(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        throw new IllegalArgumentException(createErrorMessage(dataset));
    }
}

private String createErrorMessage(XYDataset dataset) {
    StringBuilder message = new StringBuilder("dataset (type " + dataset.getClass().getName() + ") has wrong type:");
    if (!IntervalXYDataset.class.isAssignableFrom(dataset.getClass())) {
        message.append(" it is no IntervalXYDataset");
    }
    if (!TableXYDataset.class.isAssignableFrom(dataset.getClass())) {
        message.append(" and it is no TableXYDataset");
    }
    return message.toString();
}

private double calculateTotal(XYDataset dataset, int item, double value) {
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
        value = value / total;
    }
    return total;
}

private double[] calculateBaseValues(XYDataset dataset, int series, int item, double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v > 0) {
                positiveBase += v;
            } else {
                negativeBase += v;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private double[] calculateTranslatedValues(double value, double positiveBase, double negativeBase, Rectangle2D dataArea, ValueAxis rangeAxis, XYPlot plot) {
    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }
    return new double[]{translatedBase, translatedValue};
}

private double[] calculateTranslatedStartEndX(IntervalXYDataset intervalDataset, int series, int item, Rectangle2D dataArea, ValueAxis domainAxis, XYPlot plot) {
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, plot.getDomainAxisEdge());

    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, plot.getDomainAxisEdge());

    return new double[]{translatedStartX, translatedEndX};
}

private double[] calculateTranslatedWidthHeight(double translatedStartX, double translatedEndX, double translatedBase, double translatedValue) {
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        translatedStartX += cut / 2;
    }
    return new double[]{translatedWidth, translatedHeight};
}

private Rectangle2D createBar(XYPlot plot, double translatedBase, double translatedValue, double translatedEndX, double translatedStartX, double translatedWidth, double translatedHeight) {
    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedEndX, translatedHeight, translatedWidth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(translatedStartX, Math.min(translatedBase, translatedValue), translatedWidth, translatedHeight);
    }
    return bar;
}

private RectangleEdge calculateBarBase(XYPlot plot, ValueAxis rangeAxis, double value) {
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

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase, PlotRenderingInfo info, XYDataset dataset, int pass) {
    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        addEntity(info, bar, dataset, series, item);
    } else if (pass == 2) {
        drawItemLabel(g2, dataset, series, item, bar, value < 0.0);
    }
}

private void addEntity(PlotRenderingInfo info, Rectangle2D bar, XYDataset dataset, int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void drawItemLabel(Graphics2D g2, XYDataset dataset, int series, int item, Rectangle2D bar, boolean negative) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, negative);
    }
}