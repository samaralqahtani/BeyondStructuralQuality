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
    double rawValue = intervalDataset.getYValue(series, item);
    if (Double.isNaN(rawValue)) {
        return;
    }

    StackValues stack = calculateStackValues(
            dataset, (TableXYDataset) dataset, series, item, rawValue);

    BarGeometry geometry = createBarGeometry(intervalDataset, series, item,
            stack, plot, domainAxis, rangeAxis, dataArea);
    if (geometry == null) {
        return;
    }

    renderPass(g2, info, plot, dataset, series, item, pass,
            stack.value, geometry);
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

private StackValues calculateStackValues(XYDataset dataset,
                                         TableXYDataset tableDataset,
                                         int series,
                                         int item,
                                         double rawValue) {

    double total = 0.0;
    double value = rawValue;

    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal(tableDataset, item);
        value = value / total;
    }

    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double previousValue = dataset.getYValue(i, item);
        if (Double.isNaN(previousValue)) {
            continue;
        }

        if (this.renderAsPercentages) {
            previousValue = previousValue / total;
        }

        if (previousValue > 0.0) {
            positiveBase += previousValue;
        }
        else {
            negativeBase += previousValue;
        }
    }

    return new StackValues(value, positiveBase, negativeBase);
}

private BarGeometry createBarGeometry(IntervalXYDataset dataset,
                                      int series,
                                      int item,
                                      StackValues stack,
                                      XYPlot plot,
                                      ValueAxis domainAxis,
                                      ValueAxis rangeAxis,
                                      Rectangle2D dataArea) {

    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return null;
    }

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double base = stack.value > 0.0
            ? stack.positiveBase : stack.negativeBase;

    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + stack.value, dataArea, rangeEdge);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(
            startX, dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            endX, dataArea, domainEdge);

    double translatedWidth = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);

    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        translatedStartX += cut / 2.0;
    }

    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createBar(orientation, translatedStartX,
            translatedEndX, translatedBase, translatedValue,
            translatedWidth, translatedHeight);

    RectangleEdge barBase = determineBarBase(
            orientation, stack.value > 0.0, rangeAxis.isInverted());

    return new BarGeometry(bar, barBase);
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double translatedStartX,
                              double translatedEndX,
                              double translatedBase,
                              double translatedValue,
                              double translatedWidth,
                              double translatedHeight) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(translatedBase, translatedValue),
                translatedEndX,
                translatedHeight,
                translatedWidth);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                translatedStartX,
                Math.min(translatedBase, translatedValue),
                translatedWidth,
                translatedHeight);
    }

    return null;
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

private void renderPass(Graphics2D g2,
                        PlotRenderingInfo info,
                        XYPlot plot,
                        XYDataset dataset,
                        int series,
                        int item,
                        int pass,
                        double value,
                        BarGeometry geometry) {

    if (pass == 0) {
        drawShadow(g2, series, item, geometry);
    }
    else if (pass == 1) {
        drawBarAndEntity(g2, info, dataset, series, item, geometry);
    }
    else if (pass == 2) {
        drawLabel(g2, plot, dataset, series, item, value, geometry.bar);
    }
}

private void drawShadow(Graphics2D g2,
                        int series,
                        int item,
                        BarGeometry geometry) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item,
                geometry.bar, geometry.baseEdge, false);
    }
}

private void drawBarAndEntity(Graphics2D g2,
                              PlotRenderingInfo info,
                              XYDataset dataset,
                              int series,
                              int item,
                              BarGeometry geometry) {

    getBarPainter().paintBar(g2, this, series, item,
            geometry.bar, geometry.baseEdge);

    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        addEntity(entities, geometry.bar, dataset, series, item,
                geometry.bar.getCenterX(), geometry.bar.getCenterY());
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
    drawItemLabel(g2, dataset, series, item, plot, generator, bar,
            value < 0.0);
}

private static class StackValues {

    private final double value;
    private final double positiveBase;
    private final double negativeBase;

    private StackValues(double value,
                        double positiveBase,
                        double negativeBase) {
        this.value = value;
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }
}

private static class BarGeometry {

    private final Rectangle2D bar;
    private final RectangleEdge baseEdge;

    private BarGeometry(Rectangle2D bar, RectangleEdge baseEdge) {
        this.bar = bar;
        this.baseEdge = baseEdge;
    }
}