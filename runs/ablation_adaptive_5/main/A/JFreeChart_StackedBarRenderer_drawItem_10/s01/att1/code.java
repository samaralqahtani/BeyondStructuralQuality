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

    double total = calculateTotal(dataset, state, column);
    double value = normalize(dataValue.doubleValue(), total);
    boolean positive = value > 0.0;

    PlotOrientation orientation = plot.getOrientation();
    double stackBase = calculateStackBase(dataset, row, column, total, positive);
    Rectangle2D bar = createBar(
            state, dataArea, plot, domainAxis, rangeAxis,
            column, orientation, stackBase, value);
    RectangleEdge barBase = determineBarBase(
            orientation, positive, rangeAxis.isInverted());

    renderPass(g2, state, plot, dataset, row, column, pass,
            bar, barBase, stackBase, value);
}

private double calculateTotal(CategoryDataset dataset,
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

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  double total,
                                  boolean positive) {
    double stackBase = getBase();

    for (int series = 0; series < row; series++) {
        Number dataValue = dataset.getValue(series, column);
        if (dataValue == null || !isSeriesVisible(series)) {
            continue;
        }

        double value = normalize(dataValue.doubleValue(), total);
        if (belongsToStack(value, positive)) {
            stackBase += value;
        }
    }

    return stackBase;
}

private boolean belongsToStack(double value, boolean positiveStack) {
    return positiveStack ? value > 0.0 : value <= 0.0;
}

private Rectangle2D createBar(CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              CategoryPlot plot,
                              CategoryAxis domainAxis,
                              ValueAxis rangeAxis,
                              int column,
                              PlotOrientation orientation,
                              double stackBase,
                              double value) {
    double barWidth = state.getBarWidth();
    double barW0 = domainAxis.getCategoryMiddle(
            column,
            getColumnCount(),
            dataArea,
            plot.getDomainAxisEdge()) - barWidth / 2.0;

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            stackBase, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            stackBase + value, dataArea, rangeAxisEdge);

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(
            Math.abs(translatedValue - translatedBase),
            getMinimumBarLength());

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    }
    return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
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

private void renderPass(Graphics2D g2,
                        CategoryItemRendererState state,
                        CategoryPlot plot,
                        CategoryDataset dataset,
                        int row,
                        int column,
                        int pass,
                        Rectangle2D bar,
                        RectangleEdge barBase,
                        double stackBase,
                        double value) {
    switch (pass) {
        case 0:
            paintShadow(g2, row, column, bar, barBase, stackBase);
            break;
        case 1:
            paintBarAndAddEntity(
                    g2, state, dataset, row, column, bar, barBase);
            break;
        case 2:
            paintItemLabel(
                    g2, plot, dataset, row, column, bar, value);
            break;
        default:
            break;
    }
}

private void paintShadow(Graphics2D g2,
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

private void paintBarAndAddEntity(Graphics2D g2,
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

private void paintItemLabel(Graphics2D g2,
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