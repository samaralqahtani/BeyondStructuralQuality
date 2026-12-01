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

    double total = calculateStackTotal(dataset, column, state);
    double value = calculateStackValue(dataValue, total);
    double[] bases = calculateStackBases(dataset, row, column, total);
    boolean positive = value > 0.0;
    double stackBase = positive ? bases[0] : bases[1];

    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createStackedBar(
            state, dataArea, plot, domainAxis, rangeAxis, column,
            stackBase, value, orientation);

    RectangleEdge barBase = calculateStackedBarBase(
            orientation, positive, rangeAxis.isInverted());

    paintStackedBarPass(
            g2, state, plot, dataset, row, column, pass, value,
            stackBase, positive, bar, barBase);
}

private double calculateStackTotal(CategoryDataset dataset,
                                   int column,
                                   CategoryItemRendererState state) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DataUtilities.calculateColumnTotal(
            dataset, column, state.getVisibleSeriesArray());
}

private double calculateStackValue(Number value, double total) {
    double result = value.doubleValue();
    if (this.renderAsPercentages) {
        result = result / total;
    }
    return result;
}

private double[] calculateStackBases(CategoryDataset dataset,
                                     int row,
                                     int column,
                                     double total) {
    double positiveBase = getBase();
    double negativeBase = getBase();

    for (int i = 0; i < row; i++) {
        if (!isSeriesVisible(i)) {
            continue;
        }

        Number previousValue = dataset.getValue(i, column);
        if (previousValue == null) {
            continue;
        }

        double value = calculateStackValue(previousValue, total);
        if (value > 0.0) {
            positiveBase += value;
        }
        else {
            negativeBase += value;
        }
    }

    return new double[] {positiveBase, negativeBase};
}

private Rectangle2D createStackedBar(CategoryItemRendererState state,
                                     Rectangle2D dataArea,
                                     CategoryPlot plot,
                                     CategoryAxis domainAxis,
                                     ValueAxis rangeAxis,
                                     int column,
                                     double stackBase,
                                     double value,
                                     PlotOrientation orientation) {

    double barWidth = state.getBarWidth();
    double barW0 = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - barWidth / 2.0;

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

private RectangleEdge calculateStackedBarBase(PlotOrientation orientation,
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

private void paintStackedBarPass(Graphics2D g2,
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
    if (pass == 0) {
        paintStackedBarShadow(
                g2, row, column, stackBase, positive, bar, barBase);
    }
    else if (pass == 1) {
        paintStackedBar(
                g2, state, dataset, row, column, bar, barBase);
    }
    else if (pass == 2) {
        paintStackedBarLabel(
                g2, plot, dataset, row, column, value, bar);
    }
}

private void paintStackedBarShadow(Graphics2D g2,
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

private void paintStackedBar(Graphics2D g2,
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

private void paintStackedBarLabel(Graphics2D g2,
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