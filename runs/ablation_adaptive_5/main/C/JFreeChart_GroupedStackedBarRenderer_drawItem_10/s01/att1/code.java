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
    double stackBase = calculateStackBase(dataset, row, column, value > 0.0);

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
    RectangleEdge barBase = determineBarBase(
            orientation, value > 0.0, rangeAxis.isInverted());

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    drawLabel(g2, plot, dataset, row, column, value, bar);
    addEntity(state, dataset, row, column, bar);
}

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  boolean positive) {
    Comparable group = this.seriesToGroupMap.getGroup(
            dataset.getRowKey(row));
    double base = 0.0;

    for (int i = 0; i < row; i++) {
        Comparable previousGroup = this.seriesToGroupMap.getGroup(
                dataset.getRowKey(i));
        if (group.equals(previousGroup)) {
            Number previousValue = dataset.getValue(i, column);
            if (previousValue != null) {
                double value = previousValue.doubleValue();
                if ((value > 0.0) == positive) {
                    base += value;
                }
            }
        }
    }
    return base;
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }
    return positive != inverted
            ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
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

private void addEntity(CategoryItemRendererState state,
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