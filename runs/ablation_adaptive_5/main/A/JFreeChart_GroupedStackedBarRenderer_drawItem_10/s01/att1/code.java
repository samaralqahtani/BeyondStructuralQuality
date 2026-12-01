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
    double barW0 = calculateBarW0(
            plot, orientation, dataArea, domainAxis, state, row, column);

    Comparable group = this.seriesToGroupMap.getGroup(dataset.getRowKey(row));
    double stackedBase = calculateStackedBase(
            dataset, row, column, group, value > 0.0);

    Rectangle2D bar = createBar(
            dataArea, plot, rangeAxis, state, orientation,
            barW0, stackedBase, value);

    RectangleEdge barBase = determineBarBase(
            orientation, value > 0.0, rangeAxis.isInverted());

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    drawLabelIfVisible(g2, dataset, plot, row, column, value, bar);
    addEntityIfRequired(state, dataset, row, column, bar);
}

private double calculateStackedBase(CategoryDataset dataset,
                                    int row,
                                    int column,
                                    Comparable group,
                                    boolean positiveValue) {
    double base = 0.0;

    for (int i = 0; i < row; i++) {
        Comparable currentGroup = this.seriesToGroupMap.getGroup(
                dataset.getRowKey(i));
        if (!group.equals(currentGroup)) {
            continue;
        }

        Number previousValue = dataset.getValue(i, column);
        if (previousValue == null) {
            continue;
        }

        double value = previousValue.doubleValue();
        if (positiveValue ? value > 0.0 : value <= 0.0) {
            base += value;
        }
    }

    return base;
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              CategoryPlot plot,
                              ValueAxis rangeAxis,
                              CategoryItemRendererState state,
                              PlotOrientation orientation,
                              double barW0,
                              double stackedBase,
                              double value) {
    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            stackedBase, dataArea, axisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            stackedBase + value, dataArea, axisEdge);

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
        return positive == inverted
                ? RectangleEdge.RIGHT
                : RectangleEdge.LEFT;
    }

    return positive != inverted
            ? RectangleEdge.BOTTOM
            : RectangleEdge.TOP;
}

private void drawLabelIfVisible(Graphics2D g2,
                                CategoryDataset dataset,
                                CategoryPlot plot,
                                int row,
                                int column,
                                double value,
                                Rectangle2D bar) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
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