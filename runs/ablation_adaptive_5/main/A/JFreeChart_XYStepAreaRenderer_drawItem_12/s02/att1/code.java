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

    PlotOrientation orientation = plot.getOrientation();
    double xValue = dataset.getXValue(series, item);
    double yValue = dataset.getYValue(series, item);
    boolean hasValue = !Double.isNaN(yValue);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    ItemCoordinates coordinates = createCoordinates(
            xValue, yValue, dataArea, plot, domainAxis, rangeAxis);

    initializeAreaIfNecessary(
            hasValue, coordinates.x, dataArea, plot, rangeAxis, orientation);

    if (item > 0) {
        coordinates.x = addPreviousStep(
                dataset, series, item, yValue, coordinates,
                dataArea, plot, domainAxis, rangeAxis, orientation);
    }

    Shape entityArea = null;
    if (hasValue) {
        addAreaPoint(coordinates.x, coordinates.y, orientation);
        entityArea = drawItemShape(
                g2, series, item, coordinates.x, coordinates.y, orientation);
    }

    finishAreaIfNecessary(
            g2, dataset.getItemCount(series), item, hasValue,
            coordinates.x, dataArea, plot, rangeAxis, orientation);

    if (hasValue) {
        updateItemCrosshair(
                crosshairState, plot, domainAxis, rangeAxis,
                xValue, yValue, coordinates, orientation);
    }

    addItemEntity(
            state, entityArea, dataset, series, item,
            coordinates.x, coordinates.y);
}

private ItemCoordinates createCoordinates(double xValue,
                                          double yValue,
                                          Rectangle2D dataArea,
                                          XYPlot plot,
                                          ValueAxis domainAxis,
                                          ValueAxis rangeAxis) {
    double x = domainAxis.valueToJava2D(
            xValue, dataArea, plot.getDomainAxisEdge());
    double effectiveY = Double.isNaN(yValue) ? getRangeBase() : yValue;
    double y = rangeAxis.valueToJava2D(
            effectiveY, dataArea, plot.getRangeAxisEdge());

    return new ItemCoordinates(
            x, restrictValueToDataArea(y, plot, dataArea));
}

private void initializeAreaIfNecessary(boolean hasValue,
                                       double translatedX,
                                       Rectangle2D dataArea,
                                       XYPlot plot,
                                       ValueAxis rangeAxis,
                                       PlotOrientation orientation) {
    if (this.pArea != null || !hasValue) {
        return;
    }

    this.pArea = new Polygon();
    addAreaPoint(
            translatedX,
            translateRangeBase(dataArea, plot, rangeAxis),
            orientation);
}

private double addPreviousStep(XYDataset dataset,
                               int series,
                               int item,
                               double currentYValue,
                               ItemCoordinates current,
                               Rectangle2D dataArea,
                               XYPlot plot,
                               ValueAxis domainAxis,
                               ValueAxis rangeAxis,
                               PlotOrientation orientation) {
    double previousXValue = dataset.getXValue(series, item - 1);
    double previousYValue = Double.isNaN(currentYValue)
            ? Double.NaN
            : dataset.getYValue(series, item - 1);

    ItemCoordinates previous = createCoordinates(
            previousXValue, previousYValue,
            dataArea, plot, domainAxis, rangeAxis);

    if (Double.isNaN(currentYValue)) {
        current.x = previous.x;
        previous.y = current.y;
    }

    if (previous.y != current.y) {
        addAreaPoint(current.x, previous.y, orientation);
    }

    return current.x;
}

private Shape drawItemShape(Graphics2D g2,
                            int series,
                            int item,
                            double translatedX,
                            double translatedY,
                            PlotOrientation orientation) {
    double displayX = orientation == PlotOrientation.VERTICAL
            ? translatedX : translatedY;
    double displayY = orientation == PlotOrientation.VERTICAL
            ? translatedY : translatedX;

    if (!getShapesVisible()) {
        return new Rectangle2D.Double(
                displayX - 2.0, displayY - 2.0, 4.0, 4.0);
    }

    Shape shape = ShapeUtilities.createTranslatedShape(
            getItemShape(series, item), displayX, displayY);

    if (isShapesFilled()) {
        g2.fill(shape);
    } else {
        g2.draw(shape);
    }

    return shape;
}

private void finishAreaIfNecessary(Graphics2D g2,
                                   int itemCount,
                                   int item,
                                   boolean hasValue,
                                   double translatedX,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis rangeAxis,
                                   PlotOrientation orientation) {
    boolean endOfArea = item == itemCount - 1 || !hasValue;
    if (!getPlotArea() || item == 0 || this.pArea == null || !endOfArea) {
        return;
    }

    addAreaPoint(
            translatedX,
            translateRangeBase(dataArea, plot, rangeAxis),
            orientation);

    g2.fill(this.pArea);

    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }

    this.pArea = null;
}

private double translateRangeBase(Rectangle2D dataArea,
                                  XYPlot plot,
                                  ValueAxis rangeAxis) {
    double translatedBase = rangeAxis.valueToJava2D(
            getRangeBase(), dataArea, plot.getRangeAxisEdge());
    return restrictValueToDataArea(translatedBase, plot, dataArea);
}

private void addAreaPoint(double translatedX,
                          double translatedY,
                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) translatedX, (int) translatedY);
    } else {
        this.pArea.addPoint((int) translatedY, (int) translatedX);
    }
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 double xValue,
                                 double yValue,
                                 ItemCoordinates coordinates,
                                 PlotOrientation orientation) {
    updateCrosshairValues(
            crosshairState,
            xValue,
            yValue,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            coordinates.x,
            coordinates.y,
            orientation);
}

private void addItemEntity(XYItemRendererState state,
                           Shape entityArea,
                           XYDataset dataset,
                           int series,
                           int item,
                           double translatedX,
                           double translatedY) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(
                entities, entityArea, dataset, series, item,
                translatedX, translatedY);
    }
}

private static final class ItemCoordinates {
    private double x;
    private double y;

    private ItemCoordinates(double x, double y) {
        this.x = x;
        this.y = y;
    }
}