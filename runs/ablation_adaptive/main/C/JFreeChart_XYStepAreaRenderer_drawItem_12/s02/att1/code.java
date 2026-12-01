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
    int itemCount = dataset.getItemCount(series);

    setGraphicsProperties(g2, series, item);

    double[] dataPoint = getDataPoint(dataset, series, item);
    double[] transDataPoint = getTranslatedDataPoint(dataPoint, domainAxis, rangeAxis, dataArea, plot);

    transDataPoint[1] = restrictValueToDataArea(transDataPoint[1], plot, dataArea);

    if (this.pArea == null && !Double.isNaN(dataPoint[1])) {
        initializeArea(transDataPoint, orientation, rangeAxis, dataArea, plot);
    }

    double[] previousDataPoint = getPreviousDataPoint(dataset, series, item);
    double[] transPreviousDataPoint = getTranslatedDataPoint(previousDataPoint, domainAxis, rangeAxis, dataArea, plot);

    transPreviousDataPoint[1] = restrictValueToDataArea(transPreviousDataPoint[1], plot, dataArea);

    handleStepPoint(transDataPoint, transPreviousDataPoint, orientation, dataPoint[1]);

    Shape shape = handleShape(series, item, orientation, transDataPoint, g2);

    if (getPlotArea() && item > 0 && this.pArea != null
            && (item == (itemCount - 1) || Double.isNaN(dataPoint[1]))) {
        fillAndDrawArea(transDataPoint, orientation, rangeAxis, dataArea, plot, g2);
    }

    if (!Double.isNaN(dataPoint[1])) {
        updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], plot.getDomainAxisIndex(domainAxis),
                plot.getRangeAxisIndex(rangeAxis), transDataPoint[0], transDataPoint[1], orientation);
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transDataPoint[0], transDataPoint[1]);
    }
}

private void setGraphicsProperties(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private double[] getDataPoint(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double y = Double.isNaN(y1) ? getRangeBase() : y1;
    return new double[]{x1, y};
}

private double[] getTranslatedDataPoint(double[] dataPoint, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double transX1 = domainAxis.valueToJava2D(dataPoint[0], dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(dataPoint[1], dataArea, plot.getRangeAxisEdge());
    return new double[]{transX1, transY1};
}

private void initializeArea(double[] transDataPoint, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    this.pArea = new Polygon();
    double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
    transY2 = restrictValueToDataArea(transY2, plot, dataArea);
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transDataPoint[0], (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY2, (int) transDataPoint[0]);
    }
}

private double[] getPreviousDataPoint(XYDataset dataset, int series, int item) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = Double.isNaN(y0) ? getRangeBase() : y0;
    return new double[]{x0, y};
}

private void handleStepPoint(double[] transDataPoint, double[] transPreviousDataPoint, PlotOrientation orientation, double y1) {
    if (Double.isNaN(y1)) {
        transDataPoint[0] = transPreviousDataPoint[0];
        transPreviousDataPoint[1] = transDataPoint[1];
    }
    if (transPreviousDataPoint[1] != transDataPoint[1]) {
        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) transDataPoint[0], (int) transPreviousDataPoint[1]);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            this.pArea.addPoint((int) transPreviousDataPoint[1], (int) transDataPoint[0]);
        }
    }
}

private Shape handleShape(int series, int item, PlotOrientation orientation, double[] transDataPoint, Graphics2D g2) {
    Shape shape = null;
    if (!Double.isNaN(transDataPoint[1])) {
        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) transDataPoint[0], (int) transDataPoint[1]);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            this.pArea.addPoint((int) transDataPoint[1], (int) transDataPoint[0]);
        }
        if (getShapesVisible()) {
            shape = getItemShape(series, item);
            if (orientation == PlotOrientation.VERTICAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, transDataPoint[0], transDataPoint[1]);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, transDataPoint[1], transDataPoint[0]);
            }
            if (isShapesFilled()) {
                g2.fill(shape);
            } else {
                g2.draw(shape);
            }
        } else {
            if (orientation == PlotOrientation.VERTICAL) {
                shape = new Rectangle2D.Double(transDataPoint[0] - 2, transDataPoint[1] - 2, 4.0, 4.0);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                shape = new Rectangle2D.Double(transDataPoint[1] - 2, transDataPoint[0] - 2, 4.0, 4.0);
            }
        }
    }
    return shape;
}

private void fillAndDrawArea(double[] transDataPoint, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, Graphics2D g2) {
    double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
    transY2 = restrictValueToDataArea(transY2, plot, dataArea);
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transDataPoint[0], (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY2, (int) transDataPoint[0]);
    }
    g2.fill(this.pArea);
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }
    this.pArea = null;
}