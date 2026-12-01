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

    RectangleEdge edgeR = plot.getRangeAxisEdge();
    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, edgeR, value, positiveBase, negativeBase);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double translatedStartX = calculateTranslatedCoordinate(domainAxis, intervalDataset.getStartXValue(series, item), dataArea, edgeD);
    double translatedEndX = calculateTranslatedCoordinate(domainAxis, intervalDataset.getEndXValue(series, item), dataArea, edgeD);

    double translatedWidth = calculateTranslatedWidth(translatedStartX, translatedEndX);
    translatedStartX = applyMargin(translatedWidth, translatedStartX);

    Rectangle2D bar = createBar(plot, translatedBase, translatedValue, translatedStartX, translatedWidth, translatedEndX);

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
            if (message.toString().contains("IntervalXYDataset")) {
                message.append(" and");
            }
            message.append(" it is no TableXYDataset");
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
    return this.renderAsPercentages ? value / total : value;
}

private double[] calculateBases(XYDataset dataset, int series, int item, double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            v = this.renderAsPercentages ? v / total : v;
            if (v > 0) {
                positiveBase += v;
            } else {
                negativeBase += v;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private double[] calculateTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double value, double positiveBase, double negativeBase) {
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

private double calculateTranslatedCoordinate(ValueAxis axis, double value, Rectangle2D dataArea, RectangleEdge edge) {
    if (Double.isNaN(value)) {
        return Double.NaN;
    }
    return axis.valueToJava2D(value, dataArea, edge);
}

private double calculateTranslatedWidth(double translatedStartX, double translatedEndX) {
    return Math.max(1, Math.abs(translatedEndX - translatedStartX));
}

private double applyMargin(double translatedWidth, double translatedStartX) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        translatedStartX += cut / 2;
    }
    return translatedStartX;
}

private Rectangle2D createBar(XYPlot plot, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth, double translatedEndX) {
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedEndX, Math.abs(translatedValue - translatedBase), translatedWidth);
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
        renderShadow(g2, series, item, bar, barBase);
    } else if (pass == 1) {
        renderBar(g2, series, item, bar, barBase, info, dataset);
    } else if (pass == 2) {
        renderItemLabel(g2, dataset, series, item, plot, bar, value);
    }
}

private void renderShadow(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    }
}

private void renderBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase, PlotRenderingInfo info, XYDataset dataset) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void renderItemLabel(Graphics2D g2, XYDataset dataset, int series, int item, XYPlot plot, Rectangle2D bar, double value) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}