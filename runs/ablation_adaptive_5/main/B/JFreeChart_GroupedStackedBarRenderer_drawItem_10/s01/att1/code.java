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

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, row, column);
    double stackBase = calculateStackBase(dataset, row, column, value);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double translatedBase = rangeAxis.valueToJava2D(
            stackBase, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            stackBase + value, dataArea, rangeAxisEdge);

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(
            Math.abs(translatedValue - translatedBase),
            getMinimumBarLength());

    Rectangle2D bar = createBar(
            orientation, barW0, barL0, barLength, state.getBarWidth());
    RectangleEdge barBase = calculateBarBase(
            orientation, value > 0.0, rangeAxis.isInverted());

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    addItemEntityIfAvailable(state, dataset, row, column, bar);
}

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  double value) {
    Comparable group = this.seriesToGroupMap.getGroup(
            dataset.getRowKey(row));
    boolean positive = value > 0.0;
    double base = 0.0;

    for (int i = 0; i < row; i++) {
        Comparable previousGroup = this.seriesToGroupMap.getGroup(
                dataset.getRowKey(i));
        if (group.equals(previousGroup)) {
            Number previousValue = dataset.getValue(i, column);
            if (previousValue != null) {
                double previous = previousValue.doubleValue();
                if ((previous > 0.0) == positive) {
                    base += previous;
                }
            }
        }
    }
    return base;
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double barW0,
                              double barL0,
                              double barLength,
                              double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, barWidth);
    }
    return new Rectangle2D.Double(
            barW0, barL0, barWidth, barLength);
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    boolean baseAtHighEnd = positive == inverted;

    if (orientation == PlotOrientation.HORIZONTAL) {
        return baseAtHighEnd ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }
    return baseAtHighEnd ? RectangleEdge.TOP : RectangleEdge.BOTTOM;
}

private void drawItemLabelIfVisible(Graphics2D g2,
                                    CategoryDataset dataset,
                                    int row,
                                    int column,
                                    CategoryPlot plot,
                                    Rectangle2D bar,
                                    double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void addItemEntityIfAvailable(CategoryItemRendererState state,
                                      CategoryDataset dataset,
                                      int row,
                                      int column,
                                      Rectangle2D bar) {
    if (state.getInfo() == null) {
        return;
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}