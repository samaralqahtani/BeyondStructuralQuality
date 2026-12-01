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
    boolean positive = value > 0.0;
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double stackBase = calculateStackBase(dataset, row, column, positive);

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            stackBase, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            stackBase + value, dataArea, rangeAxisEdge);

    Rectangle2D bar = createBar(
            orientation, state, barW0, translatedBase, translatedValue);
    RectangleEdge barBase = determineBarBase(
            orientation, positive, rangeAxis.isInverted());

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    drawLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    addEntityIfRequired(state, dataset, row, column, bar);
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

private Rectangle2D createBar(PlotOrientation orientation,
                              CategoryItemRendererState state,
                              double barW0,
                              double translatedBase,
                              double translatedValue) {
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(
            Math.abs(translatedValue - translatedBase),
            getMinimumBarLength());

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, state.getBarWidth());
    }
    return new Rectangle2D.Double(
            barW0, barL0, state.getBarWidth(), barLength);
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            return RectangleEdge.RIGHT;
        }
        return RectangleEdge.LEFT;
    }

    if ((positive && !inverted) || (!positive && inverted)) {
        return RectangleEdge.BOTTOM;
    }
    return RectangleEdge.TOP;
}

private void drawLabelIfVisible(Graphics2D g2,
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

private void addEntityIfRequired(CategoryItemRendererState state,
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