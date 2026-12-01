public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    if (!isSeriesVisible(row) || dataset.getValue(row, column) == null) {
        return;
    }

    double value = getValue(dataset, row, column);
    double total = calculateTotalIfNeeded(dataset, column, state);
    if (this.renderAsPercentages) {
        value /= total;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(domainAxis, column, dataArea, plot, state);
    double[] baseValues = calculateBaseValues(dataset, row, column, total);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    RectangleEdge barBase = determineBarBase(orientation, rangeAxis.isInverted(), value);
    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, plot, value, positiveBase, negativeBase);
    double barL0 = Math.min(translatedValues[0], translatedValues[1]);
    double barLength = Math.max(Math.abs(translatedValues[1] - translatedValues[0]), getMinimumBarLength());

    Rectangle2D bar = createBar(orientation, barW0, barL0, barLength, state);

    if (pass == 0) {
        drawShadow(g2, row, column, bar, barBase, positiveBase, negativeBase, value);
    } else if (pass == 1) {
        drawBar(g2, row, column, bar, barBase, state, dataset);
    } else if (pass == 2) {
        drawLabel(g2, dataset, row, column, plot, bar, value);
    }
}

private double getValue(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column).doubleValue();
}

private double calculateTotalIfNeeded(CategoryDataset dataset, int column, CategoryItemRendererState state) {
    if (this.renderAsPercentages) {
        return DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
    }
    return 0.0;
}

private double calculateBarW0(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateBaseValues(CategoryDataset dataset, int row, int column, double total) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                d /= total;
            }
            if (d > 0) {
                positiveBase += d;
            } else {
                negativeBase += d;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean inverted, double value) {
    boolean positive = value > 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double[] calculateTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value, double positiveBase, double negativeBase) {
    RectangleEdge location = plot.getRangeAxisEdge();
    if (value > 0) {
        return new double[]{
                rangeAxis.valueToJava2D(positiveBase, dataArea, location),
                rangeAxis.valueToJava2D(positiveBase + value, dataArea, location)
        };
    } else {
        return new double[]{
                rangeAxis.valueToJava2D(negativeBase, dataArea, location),
                rangeAxis.valueToJava2D(negativeBase + value, dataArea, location)
        };
    }
}

private Rectangle2D createBar(PlotOrientation orientation, double barW0, double barL0, double barLength, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void drawShadow(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, double positiveBase, double negativeBase, double value) {
    if (getShadowsVisible()) {
        boolean pegToBase = (value > 0 && positiveBase == getBase()) || (value <= 0 && negativeBase == getBase());
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, CategoryItemRendererState state, CategoryDataset dataset) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}