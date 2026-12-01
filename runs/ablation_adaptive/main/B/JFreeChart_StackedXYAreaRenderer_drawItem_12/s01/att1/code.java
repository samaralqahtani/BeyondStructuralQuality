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
    StackedXYAreaRendererState areaState = (StackedXYAreaRendererState) state;
    TableXYDataset tdataset = (TableXYDataset) dataset;
    int itemCount = tdataset.getItemCount();

    double[] dataPoint = getDataPoint(dataset, series, item);
    double x1 = dataPoint[0];
    double y1 = dataPoint[1];
    boolean nullPoint = dataPoint[2] == 1.0;

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handlePass0(g2, series, item, orientation, areaState, tdataset, itemCount, transX1, transY1, domainAxis, rangeAxis, dataArea, plot, seriesPaint, seriesStroke, crosshairState, x1, ph1, y1);
    } else if (pass == 1) {
        handlePass1(g2, series, item, orientation, areaState, nullPoint, transX1, transY1, seriesPaint, seriesStroke, state, dataset);
    }
}

private double[] getDataPoint(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = false;
    if (Double.isNaN(y1)) {
        y1 = 0.0;
        nullPoint = true;
    }
    return new double[]{x1, y1, nullPoint ? 1.0 : 0.0};
}

private void handlePass0(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, TableXYDataset tdataset, int itemCount, double transX1, double transY1, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, Paint seriesPaint, Stroke seriesStroke, CrosshairState crosshairState, double x1, double ph1, double y1) {
    // On first pass render the areas, line and outlines
    handleFirstItem(series, item, orientation, areaState, transX1, rangeAxis, dataArea, plot);
    addPointsToArea(orientation, areaState, transX1, transY1);
    drawPlotLines(g2, series, item, orientation, areaState, tdataset, transX1, transY1, domainAxis, rangeAxis, dataArea, plot);
    drawPlotArea(g2, series, item, orientation, areaState, itemCount, transX1, rangeAxis, dataArea, plot, seriesPaint, seriesStroke);
    updateCrosshairValues(crosshairState, x1, ph1 + y1, plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis), transX1, transY1, orientation);
}

private void handleFirstItem(int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (item == 0) {
        areaState.setSeriesArea(new Polygon());
        areaState.setLastSeriesPoints(areaState.getCurrentSeriesPoints());
        areaState.setCurrentSeriesPoints(new Stack());
        double transY2 = rangeAxis.valueToJava2D(0, dataArea, plot.getRangeAxisEdge());
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
        }
    }
}

private void addPointsToArea(PlotOrientation orientation, StackedXYAreaRendererState areaState, double transX1, double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawPlotLines(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, TableXYDataset tdataset, double transX1, double transY1, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (getPlotLines() && item > 0) {
        double x0 = tdataset.getXValue(series, item - 1);
        double y0 = tdataset.getYValue(series, item - 1);
        double ph0 = getPreviousHeight(tdataset, series, item - 1);
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y0 + ph0, dataArea, plot.getRangeAxisEdge());
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.getLine().setLine(transX0, transY0, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.getLine().setLine(transY0, transX0, transY1, transX1);
        }
        g2.draw(areaState.getLine());
    }
}

private void drawPlotArea(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, int itemCount, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, Paint seriesPaint, Stroke seriesStroke) {
    if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
        double transY2 = rangeAxis.valueToJava2D(0, dataArea, plot.getRangeAxisEdge());
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
        }
        if (series != 0) {
            Stack points = areaState.getLastSeriesPoints();
            while (!points.empty()) {
                Point point = (Point) points.pop();
                areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
            }
        }
        g2.setPaint(seriesPaint);
        g2.setStroke(seriesStroke);
        g2.fill(areaState.getSeriesArea());
        if (isOutline()) {
            g2.setStroke(lookupSeriesOutlineStroke(series));
            g2.setPaint(lookupSeriesOutlinePaint(series));
            g2.draw(areaState.getSeriesArea());
        }
    }
}

private void handlePass1(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, boolean nullPoint, double transX1, double transY1, Paint seriesPaint, Stroke seriesStroke, XYItemRendererState state, XYDataset dataset) {
    Shape shape = getPlotShape(series, item, orientation, transX1, transY1, nullPoint, seriesPaint, seriesStroke);
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && shape != null && !nullPoint) {
            String tip = null;
            XYToolTipGenerator generator = getToolTipGenerator(series, item);
            if (generator != null) {
                tip = generator.generateToolTip(dataset, series, item);
            }
            String url = null;
            if (getURLGenerator() != null) {
                url = getURLGenerator().generateURL(dataset, series, item);
            }
            XYItemEntity entity = new XYItemEntity(shape, dataset, series, item, tip, url);
            entities.add(entity);
        }
    }
}

private Shape getPlotShape(int series, int item, PlotOrientation orientation, double transX1, double transY1, boolean nullPoint, Paint seriesPaint, Stroke seriesStroke) {
    Shape shape = null;
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        if (!nullPoint) {
            if (getShapePaint() != null) {
                g2.setPaint(getShapePaint());
            } else {
                g2.setPaint(seriesPaint);
            }
            if (getShapeStroke() != null) {
                g2.setStroke(getShapeStroke());
            } else {
                g2.setStroke(seriesStroke);
            }
            g2.draw(shape);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
        }
    }
    return shape;
}