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
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double y = Double.isNaN(y1) ? getRangeBase() : y1;

    double transX1 = domainAxis.valueToJava2D(
            x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = translateRangeValue(y, rangeAxis, plot, dataArea);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    initialiseArea(transX1, transY1, y1, orientation,
            rangeAxis, plot, dataArea);

    if (item > 0) {
        transX1 = addPreviousStep(dataset, series, item, y1,
                transX1, transY1, domainAxis, rangeAxis, plot,
                dataArea, orientation);
    }

    Shape shape = drawItemShape(g2, series, item, y1,
            transX1, transY1, orientation);

    finishArea(g2, dataset.getItemCount(series), item, y1,
            transX1, rangeAxis, plot, dataArea, orientation);

    updateItemCrosshair(crosshairState, plot, domainAxis, rangeAxis,
            x1, y1, transX1, transY1, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private double translateRangeValue(double value,
                                   ValueAxis rangeAxis,
                                   XYPlot plot,
                                   Rectangle2D dataArea) {
    double translated = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge());
    return restrictValueToDataArea(translated, plot, dataArea);
}

private void initialiseArea(double transX,
                            double transY,
                            double y,
                            PlotOrientation orientation,
                            ValueAxis rangeAxis,
                            XYPlot plot,
                            Rectangle2D dataArea) {
    if (this.pArea != null || Double.isNaN(y)) {
        return;
    }

    this.pArea = new Polygon();
    double baseY = translateRangeValue(
            getRangeBase(), rangeAxis, plot, dataArea);
    addAreaPoint(transX, baseY, orientation);
}

private double addPreviousStep(XYDataset dataset,
                               int series,
                               int item,
                               double y1,
                               double transX1,
                               double transY1,
                               ValueAxis domainAxis,
                               ValueAxis rangeAxis,
                               XYPlot plot,
                               Rectangle2D dataArea,
                               PlotOrientation orientation) {

    double x0 = dataset.getXValue(series, item - 1);
    double y0 = Double.isNaN(y1)
            ? y1 : dataset.getYValue(series, item - 1);
    double previousY = Double.isNaN(y0) ? getRangeBase() : y0;

    double transX0 = domainAxis.valueToJava2D(
            x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = translateRangeValue(
            previousY, rangeAxis, plot, dataArea);

    if (Double.isNaN(y1)) {
        transX1 = transX0;
        transY0 = transY1;
    }

    if (transY0 != transY1) {
        addAreaPoint(transX1, transY0, orientation);
    }

    return transX1;
}

private Shape drawItemShape(Graphics2D g2,
                            int series,
                            int item,
                            double y,
                            double transX,
                            double transY,
                            PlotOrientation orientation) {
    if (Double.isNaN(y)) {
        return null;
    }

    addAreaPoint(transX, transY, orientation);

    Shape shape;
    if (getShapesVisible()) {
        shape = createTranslatedItemShape(
                series, item, transX, transY, orientation);
        if (isShapesFilled()) {
            g2.fill(shape);
        }
        else {
            g2.draw(shape);
        }
    }
    else {
        shape = createEntityShape(transX, transY, orientation);
    }
    return shape;
}

private Shape createTranslatedItemShape(int series,
                                        int item,
                                        double transX,
                                        double transY,
                                        PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, transX, transY);
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, transY, transX);
    }
    return shape;
}

private Shape createEntityShape(double transX,
                                double transY,
                                PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                transX - 2.0, transY - 2.0, 4.0, 4.0);
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                transY - 2.0, transX - 2.0, 4.0, 4.0);
    }
    return null;
}

private void finishArea(Graphics2D g2,
                        int itemCount,
                        int item,
                        double y,
                        double transX,
                        ValueAxis rangeAxis,
                        XYPlot plot,
                        Rectangle2D dataArea,
                        PlotOrientation orientation) {
    if (!shouldFinishArea(itemCount, item, y)) {
        return;
    }

    double baseY = translateRangeValue(
            getRangeBase(), rangeAxis, plot, dataArea);
    addAreaPoint(transX, baseY, orientation);

    g2.fill(this.pArea);
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }

    this.pArea = null;
}

private boolean shouldFinishArea(int itemCount, int item, double y) {
    return getPlotArea()
            && item > 0
            && this.pArea != null
            && (item == itemCount - 1 || Double.isNaN(y));
}

private void addAreaPoint(double transX,
                          double transY,
                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transX, (int) transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY, (int) transX);
    }
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 double x,
                                 double y,
                                 double transX,
                                 double transY,
                                 PlotOrientation orientation) {
    if (Double.isNaN(y)) {
        return;
    }

    updateCrosshairValues(
            crosshairState,
            x,
            y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            transX,
            transY,
            orientation);
}