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

    double value = calculateValue(dataset, row, column, state);
    double[] baseValues = calculateBaseValues(dataset, row, column, state);
    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value);
    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, plot, baseValues, value);
    Rectangle2D bar = calculateBar(state, dataArea, domainAxis, plot, row, column, translatedValues);

    drawBar(g2, state, row, column, pass, bar, barBase, value, dataset, plot);
}

private double calculateValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double value = dataset.getValue(row, column).doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
        value = value / total;
    }
    return value;
}

private double[] calculateBaseValues(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
    }
    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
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
    PlotOrientation orientation = plot.getOrientation();
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double[] calculateTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double[] baseValues, double value) {
    RectangleEdge location = plot.getRangeAxisEdge();
    double translatedBase;
    double translatedValue;
    boolean positive = (value > 0.0);
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(baseValues[0], dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues[0] + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(baseValues[1], dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues[1] + value, dataArea, location);
    }
    return new double[]{translatedBase, translatedValue};
}

private Rectangle2D calculateBar(CategoryItemRendererState state, Rectangle2D dataArea, CategoryAxis domainAxis, CategoryPlot plot, int row, int column, double[] translatedValues) {
    double barW0 = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
    double barL0 = Math.min(translatedValues[0], translatedValues[1]);
    double barLength = Math.max(Math.abs(translatedValues[1] - translatedValues[0]), getMinimumBarLength());
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void drawBar(Graphics2D g2, CategoryItemRendererState state, int row, int column, int pass, Rectangle2D bar, RectangleEdge barBase, double value, CategoryDataset dataset, CategoryPlot plot) {
    if (pass == 0) {
        if (getShadowsVisible()) {
            boolean pegToBase = ((value > 0.0) && (getBase() == barBase)) || ((value <= 0.0) && (getBase() == barBase));
            getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, row, column, bar, barBase);
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    } else if (pass == 2) {
        CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
        if (generator != null && isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
        }
    }
}