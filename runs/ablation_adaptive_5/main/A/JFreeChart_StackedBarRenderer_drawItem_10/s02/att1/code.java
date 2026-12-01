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
    double value = normalize(dataValue.doubleValue(), total);
    boolean positive = value > 0.0;

    PlotOrientation orientation = plot.getOrientation();
    double barWidth = state.getBarWidth();
    double barW0 = calculateBarPosition(
            domainAxis, dataArea, plot, column, barWidth);
    double stackBase = calculateStackBase(
            dataset, row, column, positive, total);

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            stackBase, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            stackBase + value, dataArea, rangeAxisEdge);

    Rectangle2D bar = createBar(
            orientation, barW0, barWidth, translatedBase, translatedValue);
    RectangleEdge barBase = determineBarBase(
            orientation, positive, rangeAxis.isInverted());

    drawPass(g2, state, plot, dataset, row, column, pass, value,
            stackBase, positive, bar, barBase);
}

private double calculateColumnTotal(CategoryDataset dataset,
                                    CategoryItemRendererState state,
                                    int column) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DataUtilities.calculateColumnTotal(
            dataset, column, state.getVisibleSeriesArray());
}

private double normalize(double value, double total) {
    return this.renderAsPercentages ? value / total : value;
}

private double calculateBarPosition(CategoryAxis domainAxis,
                                    Rectangle2D dataArea,
                                    CategoryPlot plot,
                                    int column,
                                    double barWidth) {
    return domainAxis.getCategoryMiddle(
            column,
            getColumnCount(),
            dataArea,
            plot.getDomainAxisEdge()) - barWidth / 2.0;
}

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  boolean positive,
                                  double total) {
    double stackBase = getBase();

    for (int series = 0; series < row; series++) {
        if (!isSeriesVisible(series)) {
            continue;
        }

        Number itemValue = dataset.getValue(series, column);
        if (itemValue == null) {
            continue;
        }

        double value = normalize(itemValue.doubleValue(), total);
        if ((value > 0.0) == positive) {
            stackBase += value;
        }
    }

    return stackBase;
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT
                : RectangleEdge.LEFT;
    }

    return positive != inverted
            ? RectangleEdge.BOTTOM
            : RectangleEdge.TOP;
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double barW0,
                              double barWidth,
                              double translatedBase,
                              double translatedValue) {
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
                      boolean positive,
                      Rectangle2D bar,
                      RectangleEdge barBase) {
    switch (pass) {
        case 0:
            drawShadow(g2, row, column, stackBase, positive, bar, barBase);
            break;
        case 1:
            drawBarAndEntity(
                    g2, state, dataset, row, column, bar, barBase);
            break;
        case 2:
            drawLabel(g2, plot, dataset, row, column, value, bar);
            break;
        default:
            break;
    }
}

private void drawShadow(Graphics2D g2,
                        int row,
                        int column,
                        double stackBase,
                        boolean positive,
                        Rectangle2D bar,
                        RectangleEdge barBase) {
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
                       double value,
                       Rectangle2D bar) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator == null || !isItemLabelVisible(row, column)) {
        return;
    }

    drawItemLabel(
            g2, dataset, row, column, plot, generator, bar, value < 0.0);
}