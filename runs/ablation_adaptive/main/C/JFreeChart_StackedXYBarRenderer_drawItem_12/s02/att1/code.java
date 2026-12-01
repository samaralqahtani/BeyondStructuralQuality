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
    double positiveBase = 0.0;
    double negativeBase = 0.0;
    positiveBase = calculatePositiveBase(dataset, series, item, total, positiveBase);
    negativeBase = calculateNegativeBase(dataset, series, item, total, negativeBase);

    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    translatedBase = calculateTranslatedBase(value, positiveBase, negativeBase, rangeAxis, dataArea, edgeR);
    translatedValue = calculateTranslatedValue(value, positiveBase, negativeBase, rangeAxis, dataArea, edgeR);

    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return;
    }
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, edgeD);

    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return;
    }
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, edgeD);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    translatedWidth = calculateTranslatedWidth(translatedWidth);
    translatedStartX = calculateTranslatedStartX(translatedStartX, translatedWidth);

    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    bar = calculateBar(orientation, translatedBase, translatedValue, translatedEndX, translatedWidth, translatedHeight, bar);

    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    barBase = calculateBarBase(orientation, positive, inverted, barBase);

    drawBar(g2, series, item, bar, barBase, info, dataset, pass);
}

private void validateDataset(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        String message = "dataset (type " + dataset.getClass().getName() + ") has wrong type:";
        boolean and = false;
        if (!IntervalXYDataset.class.isAssignableFrom(dataset.getClass())) {
            message += " it is no IntervalXYDataset";
            and = true;
        }
        if (!TableXYDataset.class.isAssignableFrom(dataset.getClass())) {
            if (and) {
                message += " and";
            }
            message += " it is no TableXYDataset";
        }

        throw new IllegalArgumentException(message);
    }
}

private double calculateTotal(XYDataset dataset, int item) {
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
    }
    return total;
}

private double calculatePositiveBase(XYDataset dataset, int series, int item, double total, double positiveBase) {
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v > 0) {
                positiveBase = positiveBase + v;
            }
        }
    }
    return positiveBase;
}

private double calculateNegativeBase(XYDataset dataset, int series, int item, double total, double negativeBase) {
    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v <= 0) {
                negativeBase = negativeBase + v;
            }
        }
    }
    return negativeBase;
}

private double calculateTranslatedBase(double value, double positiveBase, double negativeBase, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR) {
    double translatedBase;
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
    }
    return translatedBase;
}

private double calculateTranslatedValue(double value, double positiveBase, double negativeBase, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edgeR) {
    double translatedValue;
    if (value > 0.0) {
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    } else {
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }
    return translatedValue;
}

private double calculateTranslatedWidth(double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
    }
    return translatedWidth;
}

private double calculateTranslatedStartX(double translatedStartX, double translatedWidth) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedStartX = translatedStartX + cut / 2;
    }
    return translatedStartX;
}

private Rectangle2D calculateBar(PlotOrientation orientation, double translatedBase, double translatedValue, double translatedEndX, double translatedWidth, double translatedHeight, Rectangle2D bar) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedEndX, translatedHeight, translatedWidth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(translatedEndX, Math.min(translatedBase, translatedValue), translatedWidth, translatedHeight);
    }
    return bar;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, boolean positive, boolean inverted, RectangleEdge barBase) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }
    return barBase;
}

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase, PlotRenderingInfo info, XYDataset dataset, int pass) {
    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);

        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
            }
        }
    } else if (pass == 2) {
        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
        }
    }
}