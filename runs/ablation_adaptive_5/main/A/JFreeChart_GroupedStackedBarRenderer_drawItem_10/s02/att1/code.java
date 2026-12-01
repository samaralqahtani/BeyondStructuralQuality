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
    Comparable group = this.seriesToGroupMap.getGroup(dataset.getRowKey(row));

    double stackBase = calculateStackBase(
            dataset, row, column, group, positive);
    double barW0 = calculateBarW0(
            plot, orientation, dataArea, domainAxis, state, row, column);

    Rectangle2D bar = createBar(
            dataArea, plot, rangeAxis, orientation, state.getBarWidth(),
            barW0, stackBase, value);

    RectangleEdge barBase = determineBarBase(
            orientation, positive, rangeAxis.isInverted());

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    addEntityIfRequired(state, dataset, row, column, bar);
}

private double calculateStackBase(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  Comparable group,
                                  boolean positive) {
    double base = 0.0;

    for (int previousRow = 0; previousRow < row; previousRow++) {
        Comparable previousGroup = this.seriesToGroupMap.getGroup(
                dataset.getRowKey(previousRow));

        if (!group.equals(previousGroup)) {
            continue;
        }

        Number previousValue = dataset.getValue(previousRow, column);
        if (previousValue == null) {
            continue;
        }

        double value = previousValue.doubleValue();
        if ((value > 0.0) == positive) {
            base += value;
        }
    }

    return base;
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              CategoryPlot plot,
                              ValueAxis rangeAxis,
                              PlotOrientation orientation,
                              double barWidth,
                              double barW0,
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

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.LEFT
                : RectangleEdge.RIGHT;
    }

    return positive == inverted
            ? RectangleEdge.TOP
            : RectangleEdge.BOTTOM;
}

private void drawItemLabelIfVisible(Graphics2D g2,
                                    CategoryDataset dataset,
                                    int row,
                                    int column,
                                    CategoryPlot plot,
                                    Rectangle2D bar,
                                    double value) {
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