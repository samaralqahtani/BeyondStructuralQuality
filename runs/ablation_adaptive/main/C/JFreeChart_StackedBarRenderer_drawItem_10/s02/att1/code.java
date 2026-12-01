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

    if (!isSeriesVisible(row) || isDataValueNull(dataset, row, column)) {
        return;
    }

    double value = calculateValue(dataset, row, column, state);
    double barW0 = calculateBarW0(domainAxis, column, dataArea, plot, state);
    double[] baseValues = calculateBaseValues(dataset, row, column, state);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value);
    double[] translatedValues = calculateTranslatedValues(rangeAxis, positiveBase, negativeBase, value, dataArea, plot);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    Rectangle2D bar = calculateBar(plot.getOrientation(), barW0, translatedBase, translatedValue, state);

    if (pass == 0) {
        drawBarShadow(g2, row, column, bar, positiveBase, negativeBase, barBase);
    } else if (pass == 1) {
        drawBar(g2, row, column, bar, barBase, state, dataset);
    } else if (pass == 2) {
        drawItemLabel(g2, dataset, row, column, plot, bar, value);
    }
}

private boolean isDataValueNull(CategoryDataset dataset, int row, int column) {
    Number dataValue = dataset.getValue(row, column);
    return dataValue == null;
}

private double calculateValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double value = dataset.getValue(row, column).doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
        value = value / total;
    }
    return value;
}

private double calculateBarW0(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateBaseValues(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;
    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
                d = d / total;
            }
            if (d > 0) {
                positiveBase = positiveBase + d;
            } else {
                negativeBase = negativeBase + d;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private RectangleEdge calculateBarBase(CategoryPlot plot, ValueAxis rangeAxis, double value) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double[] calculateTranslatedValues(ValueAxis rangeAxis, double positiveBase, double negativeBase, double value, Rectangle2D dataArea, CategoryPlot plot) {
    double translatedBase;
    double translatedValue;
    RectangleEdge location = plot.getRangeAxisEdge();
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }
    return new double[]{translatedBase, translatedValue};
}

private Rectangle2D calculateBar(PlotOrientation orientation, double barW0, double translatedBase, double translatedValue, CategoryItemRendererState state) {
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void drawBarShadow(Graphics2D g2, int row, int column, Rectangle2D bar, double positiveBase, double negativeBase, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        boolean pegToBase = ((bar.getHeight() > 0.0) && (positiveBase == getBase())) || ((bar.getHeight() < 0.0) && (negativeBase == getBase()));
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

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}