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

    validateDatasetType(dataset);

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double value = getYValue(intervalDataset, series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotalIfPercentage(dataset, item);
    value = adjustValueForPercentage(value, total);

    BaseValues baseValues = calculateBaseValues(dataset, series, item, total);
    
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
        value > 0.0 ? baseValues.positiveBase : baseValues.negativeBase, 
        dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
        (value > 0.0 ? baseValues.positiveBase : baseValues.negativeBase) + value,
        dataArea, rangeEdge);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    Double startX = getValidatedStartX(intervalDataset, series, item);
    if (startX == null) return;
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, domainEdge);

    Double endX = getValidatedEndX(intervalDataset, series, item);
    if (endX == null) return;
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, domainEdge);

    BarDimensions dimensions = calculateBarDimensions(
        translatedStartX, translatedEndX, translatedBase, translatedValue);
    
    dimensions = applyMarginIfPresent(dimensions);

    Rectangle2D bar = createBarRectangle(plot, dimensions);
    RectangleEdge barBase = determineBarBase(plot, value, rangeAxis);

    renderBarBasedOnPass(g2, info, plot, dataset, series, item, pass, bar, barBase);
}

private void validateDatasetType(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        String message = buildDatasetErrorMessage(dataset);
        throw new IllegalArgumentException(message);
    }
}

private String buildDatasetErrorMessage(XYDataset dataset) {
    String message = "dataset (type " + dataset.getClass().getName() + ") has wrong type:";
    boolean needsAnd = false;
    
    if (!IntervalXYDataset.class.isAssignableFrom(dataset.getClass())) {
        message += " it is no IntervalXYDataset";
        needsAnd = true;
    }
    if (!TableXYDataset.class.isAssignableFrom(dataset.getClass())) {
        if (needsAnd) {
            message += " and";
        }
        message += " it is no TableXYDataset";
    }
    
    return message;
}

private double getYValue(IntervalXYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    return Double.isNaN(value) ? Double.NaN : value;
}

private double calculateTotalIfPercentage(XYDataset dataset, int item) {
    if (this.renderAsPercentages) {
        return DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
    }
    return 0.0;
}

private double adjustValueForPercentage(double value, double total) {
    return this.renderAsPercentages ? value / total : value;
}

private static class BaseValues {
    final double positiveBase;
    final double negativeBase;
    
    BaseValues(double positiveBase, double negativeBase) {
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }
}

private BaseValues calculateBaseValues(XYDataset dataset, int series, int item, double total) {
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
    
    return new BaseValues(positiveBase, negativeBase);
}

private Double getValidatedStartX(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    return Double.isNaN(startX) ? null : startX;
}

private Double getValidatedEndX(IntervalXYDataset dataset, int series, int item) {
    double endX = dataset.getEndXValue(series, item);
    return Double.isNaN(endX) ? null : endX;
}

private static class BarDimensions {
    final double startX;
    final double endX;
    final double base;
    final double value;
    final double width;
    final double height;
    
    BarDimensions(double startX, double endX, double base, double value, 
                  double width, double height) {
        this.startX = startX;
        this.endX = endX;
        this.base = base;
        this.value = value;
        this.width = width;
        this.height = height;
    }
}

private BarDimensions calculateBarDimensions(double translatedStartX, double translatedEndX,
                                           double translatedBase, double translatedValue) {
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    
    return new BarDimensions(translatedStartX, translatedEndX, translatedBase, 
                           translatedValue, translatedWidth, translatedHeight);
}

private BarDimensions applyMarginIfPresent(BarDimensions dimensions) {
    if (getMargin() > 0.0) {
        double cut = dimensions.width * getMargin();
        double adjustedWidth = dimensions.width - cut;
        double adjustedStartX = dimensions.startX + cut / 2;
        
        return new BarDimensions(adjustedStartX, dimensions.endX, dimensions.base,
                               dimensions.value, adjustedWidth, dimensions.height);
    }
    return dimensions;
}

private Rectangle2D createBarRectangle(XYPlot plot, BarDimensions dimensions) {
    PlotOrientation orientation = plot.getOrientation();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
            Math.min(dimensions.base, dimensions.value),
            dimensions.endX,
            Math.abs(dimensions.value - dimensions.base),
            dimensions.width);
    } else {
        return new Rectangle2D.Double(
            dimensions.startX,
            Math.min(dimensions.base, dimensions.value),
            dimensions.width,
            Math.abs(dimensions.value - dimensions.base));
    }
}

private RectangleEdge determineBarBase(XYPlot plot, double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? 
               RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? 
               RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void renderBarBasedOnPass(Graphics2D g2, PlotRenderingInfo info, XYPlot plot,
                                XYDataset dataset, int series, int item, int pass,
                                Rectangle2D bar, RectangleEdge barBase) {
    switch (pass) {
        case 0:
            handlePassZero(g2, bar, barBase);
            break;
        case 1:
            handlePassOne(g2, info, plot, dataset, series, item, bar, barBase);
            break;
        case 2:
            handlePassTwo(g2, dataset, series, item, plot, bar);
            break;
    }
}

private void handlePassZero(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, 0, 0, bar, barBase, false);
    }
}

private void handlePassOne(Graphics2D g2, PlotRenderingInfo info, XYPlot plot,
                          XYDataset dataset, int series, int item, 
                          Rectangle2D bar, RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item,
                    bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void handlePassTwo(Graphics2D g2, XYDataset dataset, int series, int item,
                          XYPlot plot, Rectangle2D bar) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                bar.getHeight() < 0.0);
    }
}