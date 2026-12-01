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

    double total = calculateTotal(tableDataset, item);
    value = normalize(value, total);

    double[] bases = calculateBases(dataset, series, item, total);
    double base = value > 0.0 ? bases[0] : bases[1];

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            base + value, dataArea, rangeEdge);

    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return;
    }

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(
            startX, dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            endX, dataArea, domainEdge);

    Rectangle2D bar = createBar(
            plot.getOrientation(),
            translatedStartX,
            translatedEndX,
            translatedBase,
            translatedValue);

    RectangleEdge barBase = calculateBarBase(
            plot.getOrientation(), value > 0.0, rangeAxis.isInverted());

    drawItemPass(g2, info, plot, dataset, series, item, pass,
            value, bar, barBase);
}

private void validateDataset(XYDataset dataset) {
    boolean intervalDataset = dataset instanceof IntervalXYDataset;
    boolean tableDataset = dataset instanceof TableXYDataset;

    if (intervalDataset && tableDataset) {
        return;
    }

    String message = "dataset (type " + dataset.getClass().getName()
            + ") has wrong type:";

    if (!intervalDataset) {
        message += " it is no IntervalXYDataset";
    }
    if (!tableDataset) {
        if (!intervalDataset) {
            message += " and";
        }
        message += " it is no TableXYDataset";
    }

    throw new IllegalArgumentException(message);
}

private double calculateTotal(TableXYDataset dataset, int item) {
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

private double[] calculateBases(XYDataset dataset,
                                int series,
                                int item,
                                double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double value = dataset.getYValue(i, item);
        if (!Double.isNaN(value)) {
            value = normalize(value, total);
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

private Rectangle2D createBar(PlotOrientation orientation,
                              double translatedStartX,
                              double translatedEndX,
                              double translatedBase,
                              double translatedValue) {
    double width = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double height = Math.abs(translatedValue - translatedBase);

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = width * margin;
        width -= cut;
        translatedStartX += cut / 2.0;
    }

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

private void drawItemPass(Graphics2D g2,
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
        drawBarAndEntity(g2, info, dataset, series, item, bar, barBase);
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