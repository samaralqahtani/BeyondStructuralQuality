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

    if (!isValidDataset(dataset)) {
        throw new IllegalArgumentException(getInvalidDatasetMessage(dataset));
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotalIfNeeded(dataset, item);
    value = adjustValueForPercentage(value, total);

    double[] bases = calculateBases(dataset, series, item, total);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

    double[] translatedValues = calculateTranslatedValues(value, positiveBase, negativeBase, rangeAxis, dataArea, plot);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double[] translatedXValues = calculateTranslatedXValues(intervalDataset, series, item, domainAxis, dataArea, plot);
    double translatedStartX = translatedXValues[0];
    double translatedEndX = translatedXValues[1];

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    translatedWidth = applyMargin(translatedWidth);
    translatedStartX += calculateMarginOffset(translatedWidth);

    Rectangle2D bar = createBarRectangle(plot, translatedBase, translatedValue, translatedStartX, translatedWidth, translatedHeight);

    RectangleEdge barBase = determineBarBase(plot, value, rangeAxis);

    renderBar(g2, pass, series, item, bar, barBase, info, dataset, plot, value);
}

private boolean isValidDataset(XYDataset dataset) {
    return dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset;
}

private String getInvalidDatasetMessage(XYDataset dataset) {
    StringBuilder message = new StringBuilder("dataset (type " + dataset.getClass().getName() + ") has wrong type:");
    if (!(dataset instanceof IntervalXYDataset)) {
        message.append(" it is no IntervalXYDataset");
    }
    if (!(dataset instanceof TableXYDataset)) {
        if (message.toString().contains("IntervalXYDataset")) {
            message.append(" and");
        }
        message.append(" it is no TableXYDataset");
    }
    return message.toString();
}

private double calculateTotalIfNeeded(XYDataset dataset, int item) {
    if (this.renderAsPercentages) {
        return DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
    }
    return 0.0;
}

private double adjustValueForPercentage(double value, double total) {
    return this.renderAsPercentages ? value / total : value;
}

private double[] calculateBases(XYDataset dataset, int series, int item, double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            v = adjustValueForPercentage(v, total);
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
    double translatedBase = rangeAxis.valueToJava2D(value > 0 ? positiveBase : negativeBase, dataArea, edgeR);
    double translatedValue = rangeAxis.valueToJava2D(value > 0 ? positiveBase + value : negativeBase + value, dataArea, edgeR);
    return new double[]{translatedBase, translatedValue};
}

private double[] calculateTranslatedXValues(IntervalXYDataset intervalDataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);

    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return new double[]{Double.NaN, Double.NaN};
    }

    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, edgeD);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, edgeD);
    return new double[]{translatedStartX, translatedEndX};
}

private double applyMargin(double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        return translatedWidth - cut;
    }
    return translatedWidth;
}

private double calculateMarginOffset(double translatedWidth) {
    return getMargin() > 0.0 ? translatedWidth * getMargin() / 2 : 0.0;
}

private Rectangle2D createBarRectangle(XYPlot plot, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth, double translatedHeight) {
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedStartX, translatedHeight, translatedWidth);
    } else {
        return new Rectangle2D.Double(translatedStartX, Math.min(translatedBase, translatedValue), translatedWidth, translatedHeight);
    }
}

private RectangleEdge determineBarBase(XYPlot plot, double value, ValueAxis rangeAxis) {
    boolean positive = value > 0.0;
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void renderBar(Graphics2D g2, int pass, int series, int item, Rectangle2D bar, RectangleEdge barBase, PlotRenderingInfo info, XYDataset dataset, XYPlot plot, double value) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        addEntityIfNeeded(info, bar, dataset, series, item);
    } else if (pass == 2 && isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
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