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
    boolean nullValue = Double.isNaN(yValue);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    ItemCoordinates coordinates = translate(
            xValue,
            nullValue ? getRangeBase() : yValue,
            dataArea,
            plot,
            domainAxis,
            rangeAxis
    );

    initializeAreaIfRequired(
            nullValue, coordinates.x, dataArea, plot, rangeAxis, orientation
    );

    if (item > 0) {
        addStepPoint(
                dataset, series, item, nullValue, coordinates, dataArea,
                plot, domainAxis, rangeAxis, orientation
        );
    }

    Shape shape = null;
    if (!nullValue) {
        addAreaPoint(coordinates.x, coordinates.y, orientation);
        shape = drawItemShape(
                g2, series, item, coordinates.x, coordinates.y, orientation
        );
    }

    int itemCount = dataset.getItemCount(series);
    if (shouldCompleteArea(item, itemCount, nullValue)) {
        completeArea(
                g2, coordinates.x, dataArea, plot, rangeAxis, orientation
        );
    }

    if (!nullValue) {
        updateCrosshairValues(
                crosshairState,
                xValue,
                yValue,
                plot.getDomainAxisIndex(domainAxis),
                plot.getRangeAxisIndex(rangeAxis),
                coordinates.x,
                coordinates.y,
                orientation
        );
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(
                entities, shape, dataset, series, item,
                coordinates.x, coordinates.y
        );
    }
}

private ItemCoordinates translate(double x,
                                  double y,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  ValueAxis domainAxis,
                                  ValueAxis rangeAxis) {
    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge()
    );
    double translatedY = translateRangeValue(y, dataArea, plot, rangeAxis);
    return new ItemCoordinates(translatedX, translatedY);
}

private double translateRangeValue(double value,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis rangeAxis) {
    double translatedValue = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge()
    );
    return restrictValueToDataArea(translatedValue, plot, dataArea);
}

private void initializeAreaIfRequired(boolean nullValue,
                                      double translatedX,
                                      Rectangle2D dataArea,
                                      XYPlot plot,
                                      ValueAxis rangeAxis,
                                      PlotOrientation orientation) {
    if (this.pArea != null || nullValue) {
        return;
    }

    this.pArea = new Polygon();
    double translatedBase = translateRangeValue(
            getRangeBase(), dataArea, plot, rangeAxis
    );
    addPoint(this.pArea, translatedX, translatedBase, orientation);
}

private void addStepPoint(XYDataset dataset,
                          int series,
                          int item,
                          boolean nullValue,
                          ItemCoordinates current,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          PlotOrientation orientation) {
    double previousX = dataset.getXValue(series, item - 1);
    double previousY = nullValue
            ? Double.NaN
            : dataset.getYValue(series, item - 1);

    ItemCoordinates previous = translate(
            previousX,
            Double.isNaN(previousY) ? getRangeBase() : previousY,
            dataArea,
            plot,
            domainAxis,
            rangeAxis
    );

    if (nullValue) {
        current.x = previous.x;
        previous.y = current.y;
    }

    if (previous.y != current.y) {
        addPoint(this.pArea, current.x, previous.y, orientation);
    }
}

private void addAreaPoint(double translatedX,
                          double translatedY,
                          PlotOrientation orientation) {
    addPoint(this.pArea, translatedX, translatedY, orientation);
}

private void addPoint(Polygon area,
                      double translatedX,
                      double translatedY,
                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        area.addPoint((int) translatedX, (int) translatedY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        area.addPoint((int) translatedY, (int) translatedX);
    }
}

private Shape drawItemShape(Graphics2D g2,
                            int series,
                            int item,
                            double translatedX,
                            double translatedY,
                            PlotOrientation orientation) {
    if (!getShapesVisible()) {
        return createEntityShape(translatedX, translatedY, orientation);
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, translatedX, translatedY
        );
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, translatedY, translatedX
        );
    }

    if (isShapesFilled()) {
        g2.fill(shape);
    } else {
        g2.draw(shape);
    }
    return shape;
}

private Shape createEntityShape(double translatedX,
                                double translatedY,
                                PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                translatedX - 2.0, translatedY - 2.0, 4.0, 4.0
        );
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                translatedY - 2.0, translatedX - 2.0, 4.0, 4.0
        );
    }
    return null;
}

private boolean shouldCompleteArea(int item,
                                   int itemCount,
                                   boolean nullValue) {
    return getPlotArea()
            && item > 0
            && this.pArea != null
            && (item == itemCount - 1 || nullValue);
}

private void completeArea(Graphics2D g2,
                          double translatedX,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis rangeAxis,
                          PlotOrientation orientation) {
    double translatedBase = translateRangeValue(
            getRangeBase(), dataArea, plot, rangeAxis
    );
    addPoint(this.pArea, translatedX, translatedBase, orientation);

    g2.fill(this.pArea);
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }

    this.pArea = null;
}

private static final class ItemCoordinates {
    private double x;
    private double y;

    private ItemCoordinates(double x, double y) {
        this.x = x;
        this.y = y;
    }
}