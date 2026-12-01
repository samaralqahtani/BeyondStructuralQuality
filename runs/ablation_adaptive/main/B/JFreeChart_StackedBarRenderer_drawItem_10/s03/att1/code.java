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
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);
    double[] baseValues = calculateBaseValues(dataset, row, column, state);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    RectangleEdge barBase = calculateBarBase(orientation, value, rangeAxis);
    RectangleEdge location = plot.getRangeAxisEdge();

    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, location, positiveBase, negativeBase, value);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    Rectangle2D bar = calculateBar(orientation, barW0, barL0, state, barLength);
    drawBarByPass(g2, row, column, bar, barBase, positiveBase, negativeBase, value, state, dataset, plot, pass);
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

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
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

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value, ValueAxis rangeAxis) {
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

private double[] calculateTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double positiveBase, double negativeBase, double value) {
    double translatedBase;
    double translatedValue;
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }
    return new double[]{translatedBase, translatedValue};
}

private Rectangle2D calculateBar(PlotOrientation orientation, double barW0, double barL0, CategoryItemRendererState state, double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void drawBarByPass(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, double positiveBase, double negativeBase, double value, CategoryItemRendererState state, CategoryDataset dataset, CategoryPlot plot, int pass) {
    if (pass == 0) {
        if (getShadowsVisible()) {
            boolean pegToBase = (value > 0.0 && (positiveBase == getBase())) || (value <= 0.0 && (negativeBase == getBase()));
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