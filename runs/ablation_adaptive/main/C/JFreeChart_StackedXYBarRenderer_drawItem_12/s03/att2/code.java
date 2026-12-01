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

    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        throw new IllegalArgumentException("dataset has wrong type");
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
        value = value / total;
    }

    double base = calculateBase(dataset, series, item, total);
    double translatedBase = calculateTranslatedBase(rangeAxis, dataArea, plot.getRangeAxisEdge(), base);
    double translatedValue = calculateTranslatedValue(rangeAxis, dataArea, plot.getRangeAxisEdge(), base, value);

    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return;
    }

    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, plot.getDomainAxisEdge());
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, plot.getDomainAxisEdge());
    double translatedWidth = calculateTranslatedWidth(translatedStartX, translatedEndX);

    Rectangle2D bar = calculateBar(plot.getOrientation(), translatedBase, translatedValue, translatedStartX, translatedWidth);
    RectangleEdge barBase = calculateBarBase(plot.getOrientation(), rangeAxis.isInverted(), value > 0.0);

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        addEntity(info, bar, dataset, series, item);
    } else if (pass == 2 && isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, getItemLabelGenerator(series, item), bar, value < 0.0);
    }
}

private double calculateBase(XYDataset dataset, int series, int item, double total) {
    double base = 0.0;
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            base += v;
        }
    }
    return base;
}

private double calculateTranslatedBase(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double base) {
    return rangeAxis.valueToJava2D(base, dataArea, edgeR);
}

private double calculateTranslatedValue(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR, double base, double value) {
    return rangeAxis.valueToJava2D(base + value, dataArea, edgeR);
}

private double calculateTranslatedWidth(double translatedStartX, double translatedEndX) {
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth -= cut;
        translatedStartX += cut / 2;
    }
    return translatedWidth;
}

private Rectangle2D calculateBar(PlotOrientation orientation, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedStartX, Math.abs(translatedValue - translatedBase), translatedWidth);
    } else {
        return new Rectangle2D.Double(translatedStartX, Math.min(translatedBase, translatedValue), translatedWidth, Math.abs(translatedValue - translatedBase));
    }
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, boolean inverted, boolean positive) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void addEntity(PlotRenderingInfo info, Rectangle2D bar, XYDataset dataset, int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}