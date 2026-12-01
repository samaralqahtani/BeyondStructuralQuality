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

    double total = calculateTotal(dataset, column, state);
    double value = normalise(dataValue.doubleValue(), total);
    double[] bases = calculateStackBases(dataset, row, column, total);
    boolean positive = value > 0.0;
    double base = positive ? bases[0] : bases[1];

    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createBar(
            state, dataArea, plot, domainAxis, rangeAxis, column,
            base, value, orientation);

    RectangleEdge barBase = getBarBase(
            orientation, positive, rangeAxis.isInverted());

    drawItemPass(g2, state, plot, dataset, row, column, pass, value,
            base, positive, bar, barBase);
}

private double calculateTotal(CategoryDataset dataset,
                              int column,
                              CategoryItemRendererState state) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DataUtilities.calculateColumnTotal(
            dataset, column, state.getVisibleSeriesArray());
}

private double normalise(double value, double total) {
    if (this.renderAsPercentages) {
        return value / total;
    }
    return value;
}

private double[] calculateStackBases(CategoryDataset dataset,
                                     int row,
                                     int column,
                                     double total) {
    double positiveBase = getBase();
    double negativeBase = getBase();

    for (int i = 0; i < row; i++) {
        Number item = dataset.getValue(i, column);
        if (item != null && isSeriesVisible(i)) {
            double value = normalise(item.doubleValue(), total);
            if (value > 0.0) {
                positiveBase += value;
            }
            else {
                negativeBase += value;
            }
        }
    }

    return new double[] {positiveBase, negativeBase};
}

private Rectangle2D createBar(CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              CategoryPlot plot,
                              CategoryAxis domainAxis,
                              ValueAxis rangeAxis,
                              int column,
                              double base,
                              double value,
                              PlotOrientation orientation) {

    double barWidth = state.getBarWidth();
    double barW0 = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - barWidth / 2.0;

    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, axisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + value, dataArea, axisEdge);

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

private RectangleEdge getBarBase(PlotOrientation orientation,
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

private void drawItemPass(Graphics2D g2,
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
        drawBarShadow(g2, row, column, positive, stackBase, bar, barBase);
    }
    else if (pass == 1) {
        drawBarAndEntity(
                g2, state, dataset, row, column, bar, barBase);
    }
    else if (pass == 2) {
        drawLabel(g2, plot, dataset, row, column, value, bar);
    }
}

private void drawBarShadow(Graphics2D g2,
                           int row,
                           int column,
                           boolean positive,
                           double stackBase,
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

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}