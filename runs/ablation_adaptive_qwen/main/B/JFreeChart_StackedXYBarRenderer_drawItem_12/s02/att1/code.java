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

    double total = calculateTotalIfNeeded(dataset, item, value);
    double[] bases = calculateBases(dataset, series, item, total);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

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

    double[] xCoordinates = calculateXCoordinates(intervalDataset, domainAxis, dataArea, series, item);
    if (xCoordinates == null) {
        return;
    }
    double translatedStartX = xCoordinates[0];
    double translatedEndX = xCoordinates[1];
    double translatedWidth = xCoordinates[2];

    Rectangle2D bar = createBarRectangle(plot.getOrientation(), translatedStartX, 
                                         translatedBase, translatedValue, translatedWidth);

    if (pass == 0) {
        handlePass0(g2, series, item, bar, plot, rangeAxis, value);
    } else if (pass == 1) {
        handlePass1(g2, series, item, bar, info, dataset, plot, rangeAxis, value);
    } else if (pass == 2) {
        handlePass2(g2, series, item, dataset, plot, bar, value);
    }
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

private double calculateTotalIfNeeded(XYDataset dataset, int item, double value) {
    if (this.renderAsPercentages) {
        return DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
    }
    return 0.0;
}

private double[] calculateBases(XYDataset dataset, int series, int item, double total) {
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

private double[] calculateXCoordinates(IntervalXYDataset intervalDataset, 
                                       ValueAxis domainAxis, Rectangle2D dataArea, 
                                       int series, int item) {
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, plot.getDomainAxisEdge());

    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, plot.getDomainAxisEdge());

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        translatedStartX = translatedStartX + cut / 2;
    }
    
    return new double[]{translatedStartX, translatedEndX, translatedWidth};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                       double translatedStartX, double translatedBase, 
                                       double translatedValue, double translatedWidth) {
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue), 
                                     translatedStartX, translatedHeight, translatedWidth);
    } else {
        return new Rectangle2D.Double(translatedStartX, 
                                     Math.min(translatedBase, translatedValue),
                                     translatedWidth, translatedHeight);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, 
                                      ValueAxis rangeAxis, boolean positive) {
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private void handlePass0(Graphics2D g2, int series, int item, Rectangle2D bar, 
                        XYPlot plot, ValueAxis rangeAxis, double value) {
    if (getShadowsVisible()) {
        boolean positive = (value > 0.0);
        RectangleEdge barBase = determineBarBase(plot.getOrientation(), rangeAxis, positive);
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    }
}

private void handlePass1(Graphics2D g2, int series, int item, Rectangle2D bar, 
                        PlotRenderingInfo info, XYDataset dataset, XYPlot plot, 
                        ValueAxis rangeAxis, double value) {
    boolean positive = (value > 0.0);
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), rangeAxis, positive);
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item,
                      bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void handlePass2(Graphics2D g2, int series, int item, XYDataset dataset, 
                        XYPlot plot, Rectangle2D bar, double value) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}