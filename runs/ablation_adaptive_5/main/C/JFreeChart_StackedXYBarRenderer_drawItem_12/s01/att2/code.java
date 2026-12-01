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

    validateStackedDataset(dataset);

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateStackTotal(dataset, item);
    value = normalizeValue(value, total);

    double base = calculateStackBase(
            dataset, series, item, total, value > 0.0);

    Rectangle2D bar = createStackedBar(
            intervalDataset, series, item, value, base, plot,
            domainAxis, rangeAxis, dataArea);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = calculateBarBase(
            plot.getOrientation(), value > 0.0, rangeAxis.isInverted());

    renderStackedBarPass(g2, info, plot, dataset, series, item, pass,
            value, bar, barBase);
}

private void validateStackedDataset(XYDataset dataset) {
    boolean interval = dataset instanceof IntervalXYDataset;
    boolean table = dataset instanceof TableXYDataset;

    if (interval && table) {
        return;
    }

    StringBuffer message = new StringBuffer();
    message.append("dataset (type ");
    message.append(dataset.getClass().getName());
    message.append(") has wrong type:");

    if (!interval) {
        message.append(" it is no IntervalXYDataset");
    }
    if (!table) {
        if (!interval) {
            message.append(" and");
        }
        message.append(" it is no TableXYDataset");
    }

    throw new IllegalArgumentException(message.toString());
}

private double calculateStackTotal(XYDataset dataset, int item) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }

    return DatasetUtilities.calculateStackTotal(
            (TableXYDataset) dataset, item);
}

private double normalizeValue(double value, double total) {
    if (this.renderAsPercentages) {
        return value / total;
    }
    return value;
}

private double calculateStackBase(XYDataset dataset,
                                  int series,
                                  int item,
                                  double total,
                                  boolean positive) {

    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double value = dataset.getYValue(i, item);
        if (!Double.isNaN(value)) {
            value = normalizeValue(value, total);
            if (value > 0.0) {
                positiveBase = positiveBase + value;
            }
            else {
                negativeBase = negativeBase + value;
            }
        }
    }

    return positive ? positiveBase : negativeBase;
}

private Rectangle2D createStackedBar(IntervalXYDataset dataset,
                                     int series,
                                     int item,
                                     double value,
                                     double base,
                                     XYPlot plot,
                                     ValueAxis domainAxis,
                                     ValueAxis rangeAxis,
                                     Rectangle2D dataArea) {

    double startX = dataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }

    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + value, dataArea, rangeEdge);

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
        width = width - cut;
        translatedStartX = translatedStartX + cut / 2.0;
    }

    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(translatedBase, translatedValue),
                translatedEndX, height, width);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                translatedStartX,
                Math.min(translatedBase, translatedValue),
                width, height);
    }

    return null;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive == inverted) {
            return RectangleEdge.RIGHT;
        }
        return RectangleEdge.LEFT;
    }

    if (positive != inverted) {
        return RectangleEdge.BOTTOM;
    }
    return RectangleEdge.TOP;
}

private void renderStackedBarPass(Graphics2D g2,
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
        paintStackedBarShadow(g2, series, item, bar, barBase);
        return;
    }

    if (pass == 1) {
        paintStackedBar(g2, info, dataset, series, item, bar, barBase);
        return;
    }

    if (pass == 2) {
        paintStackedBarLabel(
                g2, plot, dataset, series, item, value, bar);
    }
}

private void paintStackedBarShadow(Graphics2D g2,
                                   int series,
                                   int item,
                                   Rectangle2D bar,
                                   RectangleEdge barBase) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, series, item, bar, barBase, false);
    }
}

private void paintStackedBar(Graphics2D g2,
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
        addEntity(entities, bar, dataset, series, item,
                bar.getCenterX(), bar.getCenterY());
    }
}

private void paintStackedBarLabel(Graphics2D g2,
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