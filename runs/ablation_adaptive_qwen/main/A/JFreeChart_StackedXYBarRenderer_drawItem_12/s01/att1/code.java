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
    if (this.renderAsPercentages) {
        value = value / total;
    }

    StackBase stackBase = calculateStackBase(dataset, series, item, total);
    
    BarCoordinates coordinates = calculateBarCoordinates(
        plot, rangeAxis, domainAxis, dataArea, intervalDataset, 
        series, item, value, stackBase);

    if (coordinates == null) {
        return;
    }

    Rectangle2D bar = createBarRectangle(coordinates, plot.getOrientation());

    if (pass == 0) {
        handlePass0(g2, series, item, bar, plot, rangeAxis, value);
    } else if (pass == 1) {
        handlePass1(g2, series, item, bar, info);
    } else if (pass == 2) {
        handlePass2(g2, dataset, series, item, plot, bar, value);
    }
}

private void validateDatasetType(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        String message = buildValidationErrorMessage(dataset);
        throw new IllegalArgumentException(message);
    }
}

private String buildValidationErrorMessage(XYDataset dataset) {
    StringBuilder message = new StringBuilder();
    message.append("dataset (type ").append(dataset.getClass().getName()).append(") has wrong type:");
    
    boolean needsAnd = false;
    if (!IntervalXYDataset.class.isAssignableFrom(dataset.getClass())) {
        message.append(" it is no IntervalXYDataset");
        needsAnd = true;
    }
    if (!TableXYDataset.class.isAssignableFrom(dataset.getClass())) {
        if (needsAnd) {
            message.append(" and");
        }
        message.append(" it is no TableXYDataset");
    }
    
    return message.toString();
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

private StackBase calculateStackBase(XYDataset dataset, int series, int item, double total) {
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
    
    return new StackBase(positiveBase, negativeBase);
}

private BarCoordinates calculateBarCoordinates(XYPlot plot, ValueAxis rangeAxis, 
                                              ValueAxis domainAxis, Rectangle2D dataArea,
                                              IntervalXYDataset intervalDataset, 
                                              int series, int item, double value, 
                                              StackBase stackBase) {
    
    double translatedBase = translateBase(rangeAxis, dataArea, value, stackBase);
    double translatedValue = translateValue(rangeAxis, dataArea, value, stackBase);
    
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

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        translatedStartX = translatedStartX + cut / 2;
    }

    return new BarCoordinates(translatedBase, translatedValue, translatedStartX, 
                             translatedEndX, translatedWidth);
}

private double translateBase(ValueAxis rangeAxis, Rectangle2D dataArea, 
                           double value, StackBase stackBase) {
    if (value > 0.0) {
        return rangeAxis.valueToJava2D(stackBase.positiveBase, dataArea, rangeAxis.getRangeAxisEdge());
    } else {
        return rangeAxis.valueToJava2D(stackBase.negativeBase, dataArea, rangeAxis.getRangeAxisEdge());
    }
}

private double translateValue(ValueAxis rangeAxis, Rectangle2D dataArea, 
                            double value, StackBase stackBase) {
    if (value > 0.0) {
        return rangeAxis.valueToJava2D(stackBase.positiveBase + value, dataArea, rangeAxis.getRangeAxisEdge());
    } else {
        return rangeAxis.valueToJava2D(stackBase.negativeBase + value, dataArea, rangeAxis.getRangeAxisEdge());
    }
}

private Rectangle2D createBarRectangle(BarCoordinates coordinates, PlotOrientation orientation) {
    double translatedHeight = Math.abs(coordinates.translatedValue - coordinates.translatedBase);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
            Math.min(coordinates.translatedBase, coordinates.translatedValue), 
            coordinates.translatedEndX, 
            translatedHeight, 
            coordinates.translatedWidth);
    } else {
        return new Rectangle2D.Double(
            coordinates.translatedStartX,
            Math.min(coordinates.translatedBase, coordinates.translatedValue),
            coordinates.translatedWidth, 
            translatedHeight);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private void handlePass0(Graphics2D g2, int series, int item, Rectangle2D bar, 
                        XYPlot plot, ValueAxis rangeAxis, double value) {
    if (getShadowsVisible()) {
        RectangleEdge barBase = determineBarBase(plot.getOrientation(), value, rangeAxis);
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    }
}

private void handlePass1(Graphics2D g2, int series, int item, Rectangle2D bar, 
                        PlotRenderingInfo info) {
    getBarPainter().paintBar(g2, this, series, item, bar, 
                           determineBarBase(getPlot().getOrientation(), getValue(), getRangeAxis()));

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, getDataset(), series, item,
                     bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void handlePass2(Graphics2D g2, XYDataset dataset, int series, int item, 
                        XYPlot plot, Rectangle2D bar, double value) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}

private static class StackBase {
    final double positiveBase;
    final double negativeBase;
    
    StackBase(double positiveBase, double negativeBase) {
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }
}

private static class BarCoordinates {
    final double translatedBase;
    final double translatedValue;
    final double translatedStartX;
    final double translatedEndX;
    final double translatedWidth;
    
    BarCoordinates(double translatedBase, double translatedValue, 
                   double translatedStartX, double translatedEndX, double translatedWidth) {
        this.translatedBase = translatedBase;
        this.translatedValue = translatedValue;
        this.translatedStartX = translatedStartX;
        this.translatedEndX = translatedEndX;
        this.translatedWidth = translatedWidth;
    }
}