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

    IntervalXYDataset intervalDataset = requireSupportedDataset(dataset);

    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotal(dataset, item);
    value = normalize(value, total);

    double[] stackBases = calculateStackBases(dataset, series, item, total);
    double base = value > 0.0 ? stackBases[0] : stackBases[1];

    Rectangle2D bar = createBar(
            intervalDataset,
            series,
            item,
            value,
            base,
            dataArea,
            plot,
            domainAxis,
            rangeAxis);

    if (bar == null) {
        return;
    }

    RectangleEdge barBase = determineBarBase(
            plot.getOrientation(), value, rangeAxis.isInverted());

    drawPass(g2, info, plot, dataset, series, item, pass, value, bar, barBase);
}

private IntervalXYDataset requireSupportedDataset(XYDataset dataset) {
    if (dataset instanceof IntervalXYDataset
            && dataset instanceof TableXYDataset) {
        return (IntervalXYDataset) dataset;
    }

    StringBuilder message = new StringBuilder("dataset (type ")
            .append(dataset.getClass().getName())
            .append(") has wrong type:");

    if (!(dataset instanceof IntervalXYDataset)) {
        message.append(" it is no IntervalXYDataset");
    }
    if (!(dataset instanceof TableXYDataset)) {
        if (!(dataset instanceof IntervalXYDataset)) {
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
    return DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
}

private double normalize(double value, double total) {
    return this.renderAsPercentages ? value / total : value;
}

private double[] calculateStackBases(XYDataset dataset,
                                     int series,
                                     int item,
                                     double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double value = dataset.getYValue(i, item);
        if (Double.isNaN(value)) {
            continue;
        }

        value = normalize(value, total);
        if (value > 0.0) {
            positiveBase += value;
        } else {
            negativeBase += value;
        }
    }

    return new double[] {positiveBase, negativeBase};
}

private Rectangle2D createBar(IntervalXYDataset dataset,
                              int series,
                              int item,
                              double value,
                              double base,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis) {

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + value, dataArea, rangeEdge);

    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return null;
    }

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(
            startX, dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            endX, dataArea, domainEdge);

    double width = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double height = Math.abs(translatedValue - translatedBase);

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = width * margin;
        width -= cut;
        translatedStartX += cut / 2.0;
    }

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(translatedBase, translatedValue),
                translatedEndX,
                height,
                width);
    }

    return new Rectangle2D.Double(
            translatedStartX,
            Math.min(translatedBase, translatedValue),
            width,
            height);
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       double value,
                                       boolean inverted) {
    boolean positive = value > 0.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.LEFT
                : RectangleEdge.RIGHT;
    }

    return positive == inverted
            ? RectangleEdge.TOP
            : RectangleEdge.BOTTOM;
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
    switch (pass) {
        case 0:
            drawShadow(g2, series, item, bar, barBase);
            break;
        case 1:
            drawBarAndEntity(
                    g2, info, dataset, series, item, bar, barBase);
            break;
        case 2:
            drawLabel(g2, plot, dataset, series, item, value, bar);
            break;
        default:
            break;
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
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        addEntity(
                entities,
                bar,
                dataset,
                series,
                item,
                bar.getCenterX(),
                bar.getCenterY());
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

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(
            g2,
            dataset,
            series,
            item,
            plot,
            generator,
            bar,
            value < 0.0);
}