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
    double value = getYValue(intervalDataset, series, item);
    if (Double.isNaN(value)) {
        return;
    }

    double total = calculateTotal(dataset, item, value);
    double[] baseValues = calculateBaseValues(dataset, series, item, total);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    double[] translatedValues = calculateTranslatedValues(value, positiveBase, negativeBase, rangeAxis, dataArea, plot);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double[] xValues = calculateXValues(intervalDataset, series, item, domainAxis, dataArea, plot);
    double translatedStartX = xValues[0];
    double translatedEndX = xValues[1];
    double translatedWidth = xValues[2];

    Rectangle2D bar = calculateBar(translatedBase, translatedValue, translatedStartX, translatedEndX, translatedWidth, plot);
    RectangleEdge barBase = calculateBarBase(value, rangeAxis, plot);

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

private double getYValue(IntervalXYDataset intervalDataset, int series, int item) {
    return intervalDataset.getYValue(series, item);
}

private double calculateTotal(XYDataset dataset, int item, double value) {
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
        value = value / total;
    }
    return total;
}

private double[] calculateBaseValues(XYDataset dataset, int series, int item, double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v > 0) {
                positiveBase = positiveBase + v;
            } else {
                negativeBase = negativeBase + v;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private double[] calculateTranslatedValues(double value, double positiveBase, double negativeBase, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }
    return new double[]{translatedBase, translatedValue};
}

private double[] calculateXValues(IntervalXYDataset intervalDataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, edgeD);

    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, edgeD);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        translatedStartX = translatedStartX + cut / 2;
    }

    return new double[]{translatedStartX, translatedEndX, translatedWidth};
}

private Rectangle2D calculateBar(double translatedBase, double translatedValue, double translatedStartX, double translatedEndX, double translatedWidth, XYPlot plot) {
    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(Math.min(translatedBase, translatedValue), translatedEndX, Math.abs(translatedValue - translatedBase), translatedWidth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(translatedStartX, Math.min(translatedBase, translatedValue), translatedWidth, Math.abs(translatedValue - translatedBase));
    }
    return bar;
}

private RectangleEdge calculateBarBase(double value, ValueAxis rangeAxis, XYPlot plot) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    PlotOrientation orientation = plot.getOrientation();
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

        // add an entity for the item...
        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
            }
        }
    } else if (pass == 2) {
        // handle item label drawing, now that we know all the bars have been drawn...
        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, barBase == RectangleEdge.TOP);
        }
    }
}