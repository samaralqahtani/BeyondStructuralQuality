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

    // Validate dataset type
    validateDatasetType(dataset);

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Get value and exit early if NaN
    double value = intervalDataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return;
    }

    // Calculate stack totals if rendering as percentages
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DatasetUtilities.calculateStackTotal((TableXYDataset) dataset, item);
        value = value / total;
    }

    // Calculate base values for stacking
    double[] bases = calculateStackBases(dataset, series, item, total);
    double positiveBase = bases[0];
    double negativeBase = bases[1];

    // Translate coordinates
    CoordinateTranslator translator = new CoordinateTranslator(plot, domainAxis, rangeAxis, dataArea);
    TranslatedCoordinates coords = translator.translate(intervalDataset, series, item, value, positiveBase, negativeBase);

    // Exit early if translation failed
    if (coords == null) {
        return;
    }

    // Apply margin adjustments
    coords = applyMargin(coords);

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(plot.getOrientation(), coords);

    // Determine bar base edge
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), value, rangeAxis.isInverted());

    // Handle rendering passes
    renderPass(g2, pass, bar, barBase, info, dataset, series, item, plot, value);
}

private void validateDatasetType(XYDataset dataset) {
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

private double[] calculateStackBases(XYDataset dataset, int series, int item, double total) {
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

private static class CoordinateTranslator {
    private final XYPlot plot;
    private final ValueAxis domainAxis;
    private final ValueAxis rangeAxis;
    private final Rectangle2D dataArea;

    CoordinateTranslator(XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea) {
        this.plot = plot;
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.dataArea = dataArea;
    }

    TranslatedCoordinates translate(IntervalXYDataset intervalDataset, int series, int item, 
                                   double value, double positiveBase, double negativeBase) {
        RectangleEdge edgeR = plot.getRangeAxisEdge();
        double translatedBase;
        double translatedValue;
        
        if (value > 0.0) {
            translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, edgeR);
            translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, edgeR);
        } else {
            translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, edgeR);
            translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, edgeR);
        }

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

        return new TranslatedCoordinates(translatedBase, translatedValue, translatedStartX, translatedEndX);
    }
}

private static class TranslatedCoordinates {
    final double translatedBase;
    final double translatedValue;
    final double translatedStartX;
    final double translatedEndX;

    TranslatedCoordinates(double translatedBase, double translatedValue, 
                         double translatedStartX, double translatedEndX) {
        this.translatedBase = translatedBase;
        this.translatedValue = translatedValue;
        this.translatedStartX = translatedStartX;
        this.translatedEndX = translatedEndX;
    }
}

private TranslatedCoordinates applyMargin(TranslatedCoordinates coords) {
    double translatedWidth = Math.max(1, Math.abs(coords.translatedEndX - coords.translatedStartX));
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        double adjustedStartX = coords.translatedStartX + cut / 2;
        return new TranslatedCoordinates(coords.translatedBase, coords.translatedValue, 
                                       adjustedStartX, coords.translatedEndX);
    }
    
    return coords;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, TranslatedCoordinates coords) {
    double translatedWidth = Math.max(1, Math.abs(coords.translatedEndX - coords.translatedStartX));
    double translatedHeight = Math.abs(coords.translatedValue - coords.translatedBase);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(coords.translatedBase, coords.translatedValue), 
                                     coords.translatedEndX, translatedHeight, translatedWidth);
    } else {
        return new Rectangle2D.Double(coords.translatedStartX, 
                                     Math.min(coords.translatedBase, coords.translatedValue),
                                     translatedWidth, translatedHeight);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, boolean inverted) {
    boolean positive = (value > 0.0);
    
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

private void renderPass(Graphics2D g2, int pass, Rectangle2D bar, RectangleEdge barBase,
                       PlotRenderingInfo info, XYDataset dataset, int series, int item, 
                       XYPlot plot, double value) {
    if (pass == 0) {
        renderShadowPass(g2, bar, barBase, series, item);
    } else if (pass == 1) {
        renderBarPass(g2, bar, barBase, info, dataset, series, item);
    } else if (pass == 2) {
        renderItemLabelPass(g2, bar, dataset, series, item, plot, value);
    }
}

private void renderShadowPass(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, 
                             int series, int item) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, false);
    }
}

private void renderBarPass(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase,
                          PlotRenderingInfo info, XYDataset dataset, int series, int item) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    // add an entity for the item...
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item,
                    bar.getCenterX(), bar.getCenterY());
        }
    }
}

private void renderItemLabelPass(Graphics2D g2, Rectangle2D bar, XYDataset dataset, 
                                 int series, int item, XYPlot plot, double value) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
    }
}