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

    for (int i = 0; i < series; i++) {
        double v = dataset.getYValue(i, item);
        if (!Double.isNaN(v)) {
            if (this.renderAsPercentages) {
                v = v / total;
            }
            if (v > 0) {
                positiveBase = positiveBase + v;
            }
            else {
                negativeBase = negativeBase + v;
            }
        }
    }

    double translatedBase;
    double translatedValue;
    RectangleEdge edgeR = plot.getRangeAxisEdge();
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea,
                edgeR);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value,
                dataArea, edgeR);
    }
    else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea,
                edgeR);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value,
                dataArea, edgeR);
    }

    double translatedStartX = calculateTranslatedStartX(intervalDataset, dataArea, domainAxis, series, item);
    double translatedEndX = calculateTranslatedEndX(intervalDataset, dataArea, domainAxis, series, item);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX
            - translatedStartX));
    double translatedHeight = Math.abs(translatedValue - translatedBase);
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        translatedStartX = translatedStartX + cut / 2;
    }

    Rectangle2D bar = createBar(plot, value, translatedBase, translatedValue, translatedStartX, translatedWidth, translatedHeight);
    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value, bar);

    if (pass == 0) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, series, item, bar,
                    barBase, false);
        }
    }
    else if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);

        // add an entity for the item...
        if (info != null) {
            EntityCollection entities = info.getOwner()
                    .getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item,
                        bar.getCenterX(), bar.getCenterY());
            }
        }
    }
    else if (pass == 2) {
        // handle item label drawing, now that we know all the bars have
        // been drawn...
        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series,
                    item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                    value < 0.0);
        }
    }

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

private double calculateTotal(XYDataset dataset, int item) {
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal(
                (TableXYDataset) dataset, item);
    }
    return total;
}

private double calculateTranslatedStartX(IntervalXYDataset intervalDataset, Rectangle2D dataArea, ValueAxis domainAxis, int series, int item) {
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return 0;
    }
    return domainAxis.valueToJava2D(startX, dataArea, plot.getDomainAxisEdge());
}

private double calculateTranslatedEndX(IntervalXYDataset intervalDataset, Rectangle2D dataArea, ValueAxis domainAxis, int series, int item) {
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return 0;
    }
    return domainAxis.valueToJava2D(endX, dataArea, plot.getDomainAxisEdge());
}

private Rectangle2D createBar(XYPlot plot, double value, double translatedBase, double translatedValue, double translatedStartX, double translatedWidth, double translatedHeight) {
    Rectangle2D bar = null;
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(Math.min(translatedBase,
                translatedValue), translatedStartX, translatedHeight,
                translatedWidth);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(translatedStartX,
                Math.min(translatedBase, translatedValue),
                translatedWidth, translatedHeight);
    }
    return bar;
}

private RectangleEdge calculateBarBase(XYPlot plot, ValueAxis rangeAxis, double value, Rectangle2D bar) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barBase = RectangleEdge.RIGHT;
        }
        else {
            barBase = RectangleEdge.LEFT;
        }
    }
    else {
        if (positive && !inverted || !positive && inverted) {
            barBase = RectangleEdge.BOTTOM;
        }
        else {
            barBase = RectangleEdge.TOP;
        }
    }
    return barBase;
}