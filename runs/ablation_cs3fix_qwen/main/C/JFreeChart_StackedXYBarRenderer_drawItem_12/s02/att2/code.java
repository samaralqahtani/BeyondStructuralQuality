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

    double total = calculateTotalIfPercentage((TableXYDataset) dataset, item);
    if (this.renderAsPercentages) {
        value = value / total;
    }

    double[] bases = calculateStackedBases(dataset, series, item, total);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

    RectangleEdge edgeR = plot.getRangeAxisEdge();
    double translatedBase = calculateTranslatedBase(rangeAxis, dataArea, 
            edgeR, value, positiveBase, negativeBase);
    double translatedValue = calculateTranslatedValue(rangeAxis, dataArea, 
            edgeR, value, positiveBase, negativeBase);

    RectangleEdge edgeD = plot.getDomainAxisEdge();
    double translatedStartX = getTranslatedStartX(intervalDataset, domainAxis, 
            dataArea, edgeD, series, item);
    if (Double.isNaN(translatedStartX)) {
        return;
    }

    double translatedEndX = getTranslatedEndX(intervalDataset, domainAxis, 
            dataArea, edgeD, series, item);
    if (Double.isNaN(translatedEndX)) {
        return;
    }

    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        translatedStartX = translatedStartX + cut / 2;
    }

    Rectangle2D bar = createBarRectangle(plot.getOrientation(), translatedBase,
            translatedValue, translatedStartX, translatedEndX, translatedWidth, translatedHeight);

    RectangleEdge barBase = determineBarBase(plot.getOrientation(), rangeAxis.isInverted(), value > 0.0);

    renderBarBasedOnPass(g2, info, dataset, series, item, pass, bar, barBase, plot);
}

private void validateDataset(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset && dataset instanceof TableXYDataset)) {
        String message = buildDatasetErrorMessage(dataset);
        throw new IllegalArgumentException(message);
    }
}

private String buildDatasetErrorMessage(XYDataset dataset) {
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
    
    return message;
}

private double getYValue(IntervalXYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    return Double.isNaN(value) ? Double.NaN : value;
}

private double calculateTotalIfPercentage(TableXYDataset dataset, int item) {
    if (this.renderAsPercentages) {
        return DatasetUtilities.calculateStackTotal(dataset, item);
    }
    return 0.0;
}

private double[] calculateStackedBases(XYDataset dataset, int series, int item, double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v > 0) {
                positiveBase += v;
            } else {
                negativeBase += v;
            }
        }
    }
    
    return new double[]{positiveBase, negativeBase};
}

private double calculateTranslatedBase(ValueAxis rangeAxis, Rectangle2D dataArea, 
        RectangleEdge edgeR, double value, double positiveBase, double negativeBase) {
    if (value > 0.0) {
        return rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
    } else {
        return rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
    }
}

private double calculateTranslatedValue(ValueAxis rangeAxis, Rectangle2D dataArea, 
        RectangleEdge edgeR, double value, double positiveBase, double negativeBase) {
    if (value > 0.0) {
        return rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    } else {
        return rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }
}

private double getTranslatedStartX(IntervalXYDataset dataset, ValueAxis domainAxis,
        Rectangle2D dataArea, RectangleEdge edgeD, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    return Double.isNaN(startX) ? Double.NaN : domainAxis.valueToJava2D(startX, dataArea, edgeD);
}

private double getTranslatedEndX(IntervalXYDataset dataset, ValueAxis domainAxis,
        Rectangle2D dataArea, RectangleEdge edgeD, int series, int item) {
    double endX = dataset.getEndXValue(series, item);
    return Double.isNaN(endX) ? Double.NaN : domainAxis.valueToJava2D(endX, dataArea, edgeD);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
        double translatedBase, double translatedValue, double translatedStartX,
        double translatedEndX, double translatedWidth, double translatedHeight) {
        
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue),
                translatedEndX, translatedHeight, translatedWidth);
    } else {
        return new Rectangle2D.Double(translatedStartX,
                Math.min(translatedBase, translatedValue), translatedWidth, translatedHeight);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean inverted, boolean positive) {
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

private void renderBarBasedOnPass(Graphics2D g2, PlotRenderingInfo info, XYDataset dataset,
        int series, int item, int pass, Rectangle2D bar, RectangleEdge barBase, XYPlot plot) {
        
    if (pass == 0) {
        renderBarShadow(g2, series, item, bar, barBase);
    } else if (pass == 1) {
        renderBarAndAddEntity(g2, info, dataset, series, item, bar, barBase);
    } else if (pass == 2) {
        renderItemLabel(g2, dataset, series, item, bar, plot);
    }
}

private void renderBarShadow(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    }
}

private void renderBarAndAddEntity(Graphics2D g2, PlotRenderingInfo info, XYDataset dataset,
        int series, int item, Rectangle2D bar, RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item,
                    bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void renderItemLabel(Graphics2D g2, XYDataset dataset, int series, int item, Rectangle2D bar, XYPlot plot) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                dataset.getYValue(series, item) < 0.0);
    }
}