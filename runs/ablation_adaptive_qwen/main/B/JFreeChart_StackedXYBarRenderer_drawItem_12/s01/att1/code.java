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

    double total = calculateTotalIfNeeded(dataset, item);
    if (this.renderAsPercentages) {
        value = value / total;
    }

    double[] bases = calculateBases(dataset, series, item, total);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

    double translatedBase = calculateTranslatedBase(rangeAxis, dataArea, 
            value, positiveBase, negativeBase);
    double translatedValue = calculateTranslatedValue(rangeAxis, dataArea,
            value, positiveBase, negativeBase);

    double translatedStartX = getTranslatedStartX(intervalDataset, domainAxis, 
            dataArea, series, item);
    if (Double.isNaN(translatedStartX)) {
        return;
    }

    double translatedEndX = getTranslatedEndX(intervalDataset, domainAxis, 
            dataArea, series, item);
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

    Rectangle2D bar = createBarRectangle(plot.getOrientation(), translatedStartX,
            translatedBase, translatedValue, translatedWidth, translatedHeight);

    RectangleEdge barBase = determineBarBase(plot.getOrientation(), 
            rangeAxis.isInverted(), value > 0.0);

    renderBar(g2, info, plot, series, item, pass, bar, barBase, dataset, value);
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

private double getYValue(IntervalXYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    return Double.isNaN(value) ? Double.NaN : value;
}

private double calculateTotalIfNeeded(XYDataset dataset, int item) {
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

private double calculateTranslatedBase(ValueAxis rangeAxis, Rectangle2D dataArea,
        double value, double positiveBase, double negativeBase) {
    RectangleEdge edgeR = rangeAxis.getPlot().getRangeAxisEdge();
    if (value > 0.0) {
        return rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
    } else {
        return rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
    }
}

private double calculateTranslatedValue(ValueAxis rangeAxis, Rectangle2D dataArea,
        double value, double positiveBase, double negativeBase) {
    RectangleEdge edgeR = rangeAxis.getPlot().getRangeAxisEdge();
    if (value > 0.0) {
        return rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    } else {
        return rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }
}

private double getTranslatedStartX(IntervalXYDataset dataset, ValueAxis domainAxis,
        Rectangle2D dataArea, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return Double.NaN;
    }
    RectangleEdge edgeD = domainAxis.getPlot().getDomainAxisEdge();
    return domainAxis.valueToJava2D(startX, dataArea, edgeD);
}

private double getTranslatedEndX(IntervalXYDataset dataset, ValueAxis domainAxis,
        Rectangle2D dataArea, int series, int item) {
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return Double.NaN;
    }
    RectangleEdge edgeD = domainAxis.getPlot().getDomainAxisEdge();
    return domainAxis.valueToJava2D(endX, dataArea, edgeD);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
        double translatedStartX, double translatedBase, double translatedValue,
        double translatedWidth, double translatedHeight) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue),
                translatedStartX, Math.abs(translatedValue - translatedBase),
                translatedWidth);
    } else {
        return new Rectangle2D.Double(translatedStartX,
                Math.min(translatedBase, translatedValue),
                translatedWidth, Math.abs(translatedValue - translatedBase));
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
        boolean inverted, boolean positive) {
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

private void renderBar(Graphics2D g2, PlotRenderingInfo info, XYPlot plot,
        int series, int item, int pass, Rectangle2D bar, RectangleEdge barBase,
        XYDataset dataset, double value) {
        
    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        addBarEntity(info, bar, dataset, series, item);
    } else if (pass == 2) {
        renderItemLabels(g2, plot, series, item, bar, dataset, value);
    }
}

private void addBarEntity(PlotRenderingInfo info, Rectangle2D bar,
        XYDataset dataset, int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item,
                    bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void renderItemLabels(Graphics2D g2, XYPlot plot, int series, int item,
        Rectangle2D bar, XYDataset dataset, double value) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}