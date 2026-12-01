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
    double total = this.renderAsPercentages
            ? DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray())
            : 0.0;

    if (this.renderAsPercentages) {
        value /= total;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, column, state);
    double[] bases = calculateBases(dataset, row, column, total);

    double translatedBase = calculateTranslatedBase(rangeAxis, dataArea, plot, value, bases);
    double translatedValue = calculateTranslatedValue(rangeAxis, dataArea, plot, value, bases);

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, barLength, state.getBarWidth());

    switch (pass) {
        case 0 -> drawBarShadow(g2, rangeAxis, row, column, bar, orientation, value, bases);
        case 1 -> {
            drawBar(g2, rangeAxis, row, column, bar, orientation);
            addEntity(state, dataset, row, column, bar);
        }
        case 2 -> drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    }
}

private double getValue(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column).doubleValue();
}

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - state.getBarWidth() / 2.0;
}

private double[] calculateBases(CategoryDataset dataset, int row, int column, double total) {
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

private double calculateTranslatedBase(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value, double[] bases) {
    RectangleEdge location = plot.getRangeAxisEdge();
    return value > 0
            ? rangeAxis.valueToJava2D(bases[0], dataArea, location)
            : rangeAxis.valueToJava2D(bases[1], dataArea, location);
}

private double calculateTranslatedValue(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value, double[] bases) {
    RectangleEdge location = plot.getRangeAxisEdge();
    return value > 0
            ? rangeAxis.valueToJava2D(bases[0] + value, dataArea, location)
            : rangeAxis.valueToJava2D(bases[1] + value, dataArea, location);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, double barL0, double barLength, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void drawBarShadow(Graphics2D g2, ValueAxis rangeAxis, int row, int column, Rectangle2D bar, PlotOrientation orientation, double value, double[] bases) {
    if (getShadowsVisible()) {
        boolean pegToBase = (value > 0 && bases[0] == getBase()) || (value <= 0 && bases[1] == getBase());
        RectangleEdge barBase = determineBarBase(orientation, value > 0, rangeAxis.isInverted());
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void drawBar(Graphics2D g2, ValueAxis rangeAxis, int row, int column, Rectangle2D bar, PlotOrientation orientation) {
    RectangleEdge barBase = determineBarBase(orientation, bar.getHeight() > 0, rangeAxis.isInverted());
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean positive, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}