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

    if (!isSeriesVisible(row)) {
        return;
    }

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double total = calculateColumnTotal(dataset, column, state);
    double value = normalizeValue(dataValue.doubleValue(), total);
    boolean positive = value > 0.0;

    double stackBase = calculateStackBase(
            dataset, row, column, total, positive);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge barBase = calculateBarBase(
            orientation, positive, rangeAxis.isInverted());

    double barW0 = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - state.getBarWidth() / 2.0;

    Rectangle2D bar = createBar(
            dataArea, plot, rangeAxis, orientation, barW0,
            state.getBarWidth(), stackBase, value);

    if (pass == 0) {
        drawShadow(g2, row, column, bar, barBase, stackBase);
    }
    else if (pass == 1) {
        drawBarAndEntity(
                g2, state, dataset, row, column, bar, barBase);
    }
    else if (pass == 2) {
        drawLabel(g2, plot, dataset, row, column, bar, value);
    }
}

private double calculateColumnTotal(CategoryDataset dataset,
                                    int column,
                                    CategoryItemRendererState state) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DataUtilities.calculateColumnTotal(
            dataset, column, state.getVisibleSeriesArray());
}

private double normalizeValue(double value, double total) {
    if (this.renderAsPercentages) {
        return value / total;
    }
    return value;
}

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  double total,
                                  boolean positive) {
    double stackBase = getBase();

    for (int i = 0; i < row; i++) {
        if (!isSeriesVisible(i)) {
            continue;
        }

        Number previousValue = dataset.getValue(i, column);
        if (previousValue == null) {
            continue;
        }

        double value = normalizeValue(previousValue.doubleValue(), total);
        if ((value > 0.0) == positive) {
            stackBase += value;
        }
    }

    return stackBase;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }
    return positive != inverted
            ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              CategoryPlot plot,
                              ValueAxis rangeAxis,
                              PlotOrientation orientation,
                              double barW0,
                              double barWidth,
                              double stackBase,
                              double value) {
    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            stackBase, dataArea, axisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            stackBase + value, dataArea, axisEdge);

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(
            Math.abs(translatedValue - translatedBase),
            getMinimumBarLength());

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, barWidth);
    }
    return new Rectangle2D.Double(
            barW0, barL0, barWidth, barLength);
}

private void drawShadow(Graphics2D g2,
                        int row,
                        int column,
                        Rectangle2D bar,
                        RectangleEdge barBase,
                        double stackBase) {
    if (!getShadowsVisible()) {
        return;
    }

    boolean pegToBase = stackBase == getBase();
    getBarPainter().paintBarShadow(
            g2, this, row, column, bar, barBase, pegToBase);
}

private void drawBarAndEntity(Graphics2D g2,
                              CategoryItemRendererState state,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              Rectangle2D bar,
                              RectangleEdge barBase) {
    getBarPainter().paintBar(
            g2, this, row, column, bar, barBase);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawLabel(Graphics2D g2,
                       CategoryPlot plot,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       Rectangle2D bar,
                       double value) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}