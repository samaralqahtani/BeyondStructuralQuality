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

    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = rangeAxis.getRange().getUpperBound() > rangeAxis.getRange().getLowerBound() ? 
        RectangleEdge.LEFT : RectangleEdge.RIGHT;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        edgeR = rangeAxis.getRange().getUpperBound() > rangeAxis.getRange().getLowerBound() ? 
            RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
    
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
    }
    else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
    }

    double translatedStartX = getTranslatedStartX(intervalDataset, domainAxis, 
            dataArea, plot, series, item);
    if (Double.isNaN(translatedStartX)) {
        return;
    }

    double translatedEndX = getTranslatedEndX(intervalDataset, domainAxis, 
            dataArea, plot, series, item);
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

    Rectangle2D bar = createBar(plot.getOrientation(), translatedStartX, 
            translatedBase, translatedValue, translatedWidth, translatedHeight);

    RectangleEdge barBase = determineBarBase(plot, rangeAxis, value);

    renderBar(g2, info, dataset, series, item, pass, bar, barBase, value);
}

private void validateDataset(XYDataset dataset) {
    if (!(dataset instanceof IntervalXYDataset
            && dataset instanceof TableXYDataset)) {
        String message = "dataset (type " + dataset.getClass().getName()
            + ") has wrong type:";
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

private double getTranslatedStartX(IntervalXYDataset intervalDataset, 
        ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, int series, int item) {
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return Double.NaN;
    }
    RectangleEdge edgeD = domainAxis.getRange().getUpperBound() > domainAxis.getRange().getLowerBound() ? 
        RectangleEdge.LEFT : RectangleEdge.RIGHT;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        edgeD = domainAxis.getRange().getUpperBound() > domainAxis.getRange().getLowerBound() ? 
            RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
    return domainAxis.valueToJava2D(startX, dataArea, edgeD);
}

private double getTranslatedEndX(IntervalXYDataset intervalDataset,
        ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, int series, int item) {
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return Double.NaN;
    }
    RectangleEdge edgeD = domainAxis.getRange().getUpperBound() > domainAxis.getRange().getLowerBound() ? 
        RectangleEdge.LEFT : RectangleEdge.RIGHT;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        edgeD = domainAxis.getRange().getUpperBound() > domainAxis.getRange().getLowerBound() ? 
            RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
    return domainAxis.valueToJava2D(endX, dataArea, edgeD);
}

private Rectangle2D createBar(PlotOrientation orientation, double translatedStartX,
        double translatedBase, double translatedValue, double translatedWidth, 
        double translatedHeight) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(translatedBase, translatedValue), 
                translatedStartX, Math.abs(translatedValue - translatedBase), 
                translatedWidth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(translatedStartX, 
                Math.min(translatedBase, translatedValue), translatedWidth, 
                Math.abs(translatedValue - translatedBase));
    }
    return null;
}

private RectangleEdge determineBarBase(XYPlot plot, ValueAxis rangeAxis, double value) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();
    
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

private void renderBar(Graphics2D g2, PlotRenderingInfo info, XYDataset dataset,
        int series, int item, int pass, Rectangle2D bar, 
        RectangleEdge barBase, double value) {
    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar,
                    barBase, false);
        }
    } else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);

        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item,
                        bar.getCenterX(), bar.getCenterY());
            }
        }
    } else if (pass == 2) {
        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, getPlot(), generator, bar,
                    value < 0.0);
        }
    }
}