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

    double total = calculateColumnTotal(dataset, state, column);
    double value = calculateValue(dataValue, total);
    boolean positive = value > 0.0;
    double stackBase = calculateStackBase(dataset, row, column, total,
            positive);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge barBase = calculateBarBase(
            orientation, positive, rangeAxis.isInverted());
    Rectangle2D bar = createBar(state, dataArea, plot, domainAxis,
            rangeAxis, column, value, stackBase, orientation);

    drawPass(g2, state, plot, dataset, row, column, pass, value,
            stackBase, bar, barBase);
}

private double calculateColumnTotal(CategoryDataset dataset,
                                    CategoryItemRendererState state,
                                    int column) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DataUtilities.calculateColumnTotal(dataset, column,
            state.getVisibleSeriesArray());
}

private double calculateValue(Number value, double total) {
    double result = value.doubleValue();
    if (this.renderAsPercentages) {
        result = result / total;
    }
    return result;
}

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  double total,
                                  boolean positive) {
    double stackBase = getBase();

    for (int series = 0; series < row; series++) {
        Number previousValue = dataset.getValue(series, column);
        if (previousValue != null && isSeriesVisible(series)) {
            double value = calculateValue(previousValue, total);
            if ((positive && value > 0.0)
                    || (!positive && value <= 0.0)) {
                stackBase = stackBase + value;
            }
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
    return positive == inverted
            ? RectangleEdge.TOP : RectangleEdge.BOTTOM;
}

private Rectangle2D createBar(CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              CategoryPlot plot,
                              CategoryAxis domainAxis,
                              ValueAxis rangeAxis,
                              int column,
                              double value,
                              double stackBase,
                              PlotOrientation orientation) {

    double barWidth = state.getBarWidth();
    double barW0 = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - barWidth / 2.0;

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(stackBase, dataArea,
            rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(stackBase + value,
            dataArea, rangeAxisEdge);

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

private void drawPass(Graphics2D g2,
                      CategoryItemRendererState state,
                      CategoryPlot plot,
                      CategoryDataset dataset,
                      int row,
                      int column,
                      int pass,
                      double value,
                      double stackBase,
                      Rectangle2D bar,
                      RectangleEdge barBase) {

    if (pass == 0) {
        drawShadow(g2, row, column, value, stackBase, bar, barBase);
    }
    else if (pass == 1) {
        drawBarAndEntity(g2, state, dataset, row, column, bar, barBase);
    }
    else if (pass == 2) {
        drawLabel(g2, plot, dataset, row, column, value, bar);
    }
}

private void drawShadow(Graphics2D g2,
                        int row,
                        int column,
                        double value,
                        double stackBase,
                        Rectangle2D bar,
                        RectangleEdge barBase) {
    if (getShadowsVisible()) {
        boolean pegToBase = stackBase == getBase();
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, pegToBase);
    }
}

private void drawBarAndEntity(Graphics2D g2,
                              CategoryItemRendererState state,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              Rectangle2D bar,
                              RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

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
                       double value,
                       Rectangle2D bar) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}