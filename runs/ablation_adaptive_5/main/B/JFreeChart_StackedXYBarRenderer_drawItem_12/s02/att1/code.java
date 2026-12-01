public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    validateDataset(dataset);

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotal(dataset, item);
    value = normalize(value, total);

    StackBases bases = calculateStackBases(
            dataset, series, item, total);

    Rectangle2D bar = createBar(
            intervalDataset, series, item, value, bases, dataArea,
            plot, domainAxis, rangeAxis);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = determineBarBase(
            plot.getOrientation(), value > 0.0, rangeAxis.isInverted());

    drawPass(g2, info, plot, dataset, series, item, pass,
            value, bar, barBase);
}

private void validateDataset(XYDataset dataset) {
    boolean intervalDataset = dataset instanceof IntervalXYDataset;
    boolean tableDataset = dataset instanceof TableXYDataset;

    if (intervalDataset && tableDataset) {
        return;
    }

    StringBuffer message = new StringBuffer();
    message.append("dataset (type ");
    message.append(dataset.getClass().getName());
    message.append(") has wrong type:");

    if (!intervalDataset) {
        message.append(" it is no IntervalXYDataset");
    }
    if (!tableDataset) {
        if (!intervalDataset) {
            message.append(" and");
        }
        message.append(" it is no TableXYDataset");
    }

    throw new IllegalArgumentException(message.toString());
}

private double calculateTotal(XYDataset dataset, int item) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DatasetUtilities.calculateStackTotal(
            (TableXYDataset) dataset, item);
}

private double normalize(double value, double total) {
    if (this.renderAsPercentages) {
        return value / total;
    }
    return value;
}

private StackBases calculateStackBases(XYDataset dataset,
                                       int series,
                                       int item,
                                       double total) {
    StackBases bases = new StackBases();

    for (int i = 0; i < series; i++) {
        double value = dataset.getYValue(i, item);
        if (!Double.isNaN(value)) {
            value = normalize(value, total);
            if (value > 0.0) {
                bases.positive += value;
            }
            else {
                bases.negative += value;
            }
        }
    }

    return bases;
}

private Rectangle2D createBar(IntervalXYDataset dataset,
                              int series,
                              int item,
                              double value,
                              StackBases bases,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis) {

    double base = value > 0.0 ? bases.positive : bases.negative;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + value, dataArea, rangeEdge);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double startX = dataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }

    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }

    double translatedStartX = domainAxis.valueToJava2D(
            startX, dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            endX, dataArea, domainEdge);
    double translatedWidth = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(
            translatedValue - translatedBase);

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = translatedWidth * margin;
        translatedWidth -= cut;
        translatedStartX += cut / 2.0;
    }

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(translatedBase, translatedValue),
                translatedEndX,
                translatedHeight,
                translatedWidth);
    }

    return new Rectangle2D.Double(
            translatedStartX,
            Math.min(translatedBase, translatedValue),
            translatedWidth,
            translatedHeight);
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

private void drawPass(Graphics2D g2,
                      PlotRenderingInfo info,
                      XYPlot plot,
                      XYDataset dataset,
                      int series,
                      int item,
                      int pass,
                      double value,
                      Rectangle2D bar,
                      RectangleEdge barBase) {

    if (pass == 0) {
        drawShadow(g2, series, item, bar, barBase);
    }
    else if (pass == 1) {
        drawBarAndEntity(
                g2, info, dataset, series, item, bar, barBase);
    }
    else if (pass == 2) {
        drawLabel(g2, plot, dataset, series, item, value, bar);
    }
}

private void drawShadow(Graphics2D g2,
                        int series,
                        int item,
                        Rectangle2D bar,
                        RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, series, item, bar, barBase, false);
    }
}

private void drawBarAndEntity(Graphics2D g2,
                              PlotRenderingInfo info,
                              XYDataset dataset,
                              int series,
                              int item,
                              Rectangle2D bar,
                              RectangleEdge barBase) {
    getBarPainter().paintBar(
            g2, this, series, item, bar, barBase);

    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item,
                bar.getCenterX(), bar.getCenterY());
    }
}

private void drawLabel(Graphics2D g2,
                       XYPlot plot,
                       XYDataset dataset,
                       int series,
                       int item,
                       double value,
                       Rectangle2D bar) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator =
            getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator,
            bar, value < 0.0);
}

private static class StackBases {
    private double positive;
    private double negative;
}