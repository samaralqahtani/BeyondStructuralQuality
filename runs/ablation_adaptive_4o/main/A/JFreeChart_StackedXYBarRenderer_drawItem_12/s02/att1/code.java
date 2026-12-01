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

    double total = calculateTotalIfNeeded(dataset, item);
    value = adjustValueForPercentages(value, total);

    double[] bases = calculateBases(dataset, series, item, total);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

    double[] translatedValues = calculateTranslatedValues(value, positiveBase, negativeBase, rangeAxis, dataArea, plot);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double[] translatedXValues = calculateTranslatedXValues(intervalDataset, series, item, domainAxis, dataArea, plot);
    double translatedStartX = translatedXValues[0];
    double translatedEndX = translatedXValues[1];

    double translatedWidth = calculateTranslatedWidth(translatedStartX, translatedEndX);
    translatedWidth = applyMargin(translatedWidth);
    translatedStartX = adjustStartXForMargin(translatedStartX, translatedWidth);

    Rectangle2D bar = createBar(plot, translatedBase, translatedValue, translatedStartX, translatedWidth);

    RectangleEdge barBase = determineBarBase(plot, value, rangeAxis);

    renderPass(g2, pass, series, item, bar, barBase, info, dataset, plot, value);
}

private void validateDataset(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        StringBuilder message = new StringBuilder("dataset (type " + dataset.getClass().getName() + ") has wrong type:");
        if (!IntervalXYDataset.class.isAssignableFrom(dataset.getClass())) {
            message.append(" it is no IntervalXYDataset");
        }
        if (!TableXYDataset.class.isAssignableFrom(dataset.getClass())) {
            message.append(" and it is no TableXYDataset");
        }
        throw new IllegalArgumentException(message.toString());
    }
}

private double calculateTotalIfNeeded(XYDataset dataset, int item) {
    if (this.renderAsPercentages) {
        return DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
    }
    return 0.0;
}

private double adjustValueForPercentages(double value, double total) {
    if (this.renderAsPercentages) {
        return value / total;
    }
    return value;
}

private double[] calculateBases(XYDataset dataset, int series, int item, double total) {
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

private double[] calculateTranslatedValues(double value, double positiveBase, double negativeBase, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    double translatedBase;
    double translatedValue;

    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }

    return new double[]{translatedBase, translatedValue};
}

private double[] calculateTranslatedXValues(IntervalXYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double startX = dataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return new double[]{Double.NaN, Double.NaN};
    }
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, edgeD);

    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return new double[]{Double.NaN, Double.NaN};
    }
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, edgeD);

    return new double[]{translatedStartX, translatedEndX};
}

private double calculateTranslatedWidth(double translatedStartX, double translatedEndX) {
    return Math.max(1, Math.abs(translatedEndX - translatedStartX));
}

private double applyMargin(double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        return translatedWidth - cut;
    }
    return translatedWidth;
}

private double adjustStartXForMargin(double translatedStartX, double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        return translatedStartX + cut / 2;
    }
    return translatedStartX;
}

private Rectangle2D createBar(XYPlot plot, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth) {
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedStartX, Math.abs(translatedValue - translatedBase), translatedWidth);
    } else {
        return new Rectangle2D.Double(translatedStartX, Math.min(translatedBase, translatedValue), translatedWidth, Math.abs(translatedValue - translatedBase));
    }
}

private RectangleEdge determineBarBase(XYPlot plot, double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void renderPass(Graphics2D g2, int pass, int series, int item, Rectangle2D bar, RectangleEdge barBase, PlotRenderingInfo info, XYDataset dataset, XYPlot plot, double value) {
    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        addEntityIfNeeded(info, bar, dataset, series, item);
    } else if (pass == 2) {
        drawItemLabelIfNeeded(g2, dataset, series, item, plot, bar, value);
    }
}

private void addEntityIfNeeded(PlotRenderingInfo info, Rectangle2D bar, XYDataset dataset, int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void drawItemLabelIfNeeded(Graphics2D g2, XYDataset dataset, int series, int item, XYPlot plot, Rectangle2D bar, double value) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}