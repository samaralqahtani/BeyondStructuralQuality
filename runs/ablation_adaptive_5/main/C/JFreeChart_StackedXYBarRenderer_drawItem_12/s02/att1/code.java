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
    TableXYDataset tableDataset = (TableXYDataset) dataset;

    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = getStackTotal(tableDataset, item);
    value = normalize(value, total);

    boolean positive = value > 0.0;
    double base = calculateStackBase(
            dataset, series, item, total, positive);

    Rectangle2D bar = createBar(
            intervalDataset, series, item, value, base, dataArea,
            plot, domainAxis, rangeAxis);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = determineBarBase(
            plot.getOrientation(), positive, rangeAxis.isInverted());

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

private double getStackTotal(TableXYDataset dataset, int item) {
    if (!this.renderAsPercentages) {
        return 0.0;
    }
    return DatasetUtilities.calculateStackTotal(dataset, item);
}

private double normalize(double value, double total) {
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

    double base = 0.0;

    for (int i = 0; i < series; i++) {
        double value = dataset.getYValue(i, item);
        if (!Double.isNaN(value)) {
            value = normalize(value, total);
            if (belongsToStack(value, positive)) {
                base += value;
            }
        }
    }

    return base;
}

private boolean belongsToStack(double value, boolean positive) {
    if (positive) {
        return value > 0.0;
    }
    return value <= 0.0 || Double.isNaN(value);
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

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + value, dataArea, rangeEdge);

    double width = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double height = Math.abs(translatedValue - translatedBase);

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = width * margin;
        width -= cut;
        translatedStartX += cut / 2.0;
    }

    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(translatedBase, translatedValue),
                translatedEndX,
                height,
                width);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                translatedStartX,
                Math.min(translatedBase, translatedValue),
                width,
                height);
    }

    return null;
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