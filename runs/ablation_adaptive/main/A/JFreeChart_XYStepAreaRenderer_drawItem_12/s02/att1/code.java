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

        Point2D.Double point = getDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
        point.y = restrictValueToDataArea(point.y, plot, dataArea);

        if (this.pArea == null && !Double.isNaN(point.y)) {
            initializeArea(plot, rangeAxis, dataArea, point, orientation);
        }

        Point2D.Double previousPoint = getPreviousDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot, point);
        if (item > 0) {
            handleStep(plot, orientation, point, previousPoint);
        }

        Shape shape = handleShape(plot, series, item, orientation, point, g2);

        if (getPlotArea() && item > 0 && this.pArea != null
                && (item == (itemCount - 1) || Double.isNaN(point.y))) {
            finalizeArea(plot, rangeAxis, dataArea, point, orientation, g2);
        }

        if (!Double.isNaN(point.y)) {
            updateCrosshairValues(crosshairState, point.x, point.y, plot.getDomainAxisIndex(domainAxis),
                    plot.getRangeAxisIndex(rangeAxis), point.x, point.y, orientation);
        }

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addEntity(entities, shape, dataset, series, item, point.x, point.y);
        }
    }

    private void setGraphicsProperties(Graphics2D g2, int series, int item) {
        Paint paint = getItemPaint(series, item);
        Stroke seriesStroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(seriesStroke);
    }

    private Point2D.Double getDataPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        y = Double.isNaN(y) ? getRangeBase() : y;
        double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
        double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());

        return new Point2D.Double(transX, transY);
    }

    private void initializeArea(XYPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, Point2D.Double point, PlotOrientation orientation) {
        this.pArea = new Polygon();
        double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
        transY2 = restrictValueToDataArea(transY2, plot, dataArea);
        addPointToArea(orientation, point.x, transY2);
    }

    private Point2D.Double getPreviousDataPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, Point2D.Double point) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double y = Double.isNaN(y0) ? getRangeBase() : y0;
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
        transY0 = restrictValueToDataArea(transY0, plot, dataArea);

        if (Double.isNaN(point.y)) {
            point.x = transX0;
            transY0 = point.y;
        }

        return new Point2D.Double(transX0, transY0);
    }

    private void handleStep(XYPlot plot, PlotOrientation orientation, Point2D.Double point, Point2D.Double previousPoint) {
        if (previousPoint.y != point.y) {
            addPointToArea(orientation, point.x, previousPoint.y);
        }
    }

    private Shape handleShape(XYPlot plot, int series, int item, PlotOrientation orientation, Point2D.Double point, Graphics2D g2) {
        Shape shape = null;
        if (!Double.isNaN(point.y)) {
            addPointToArea(orientation, point.x, point.y);
            shape = getShape(plot, series, item, orientation, point, g2);
        }
        return shape;
    }

    private void finalizeArea(XYPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, Point2D.Double point, PlotOrientation orientation, Graphics2D g2) {
        double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
        transY2 = restrictValueToDataArea(transY2, plot, dataArea);
        addPointToArea(orientation, point.x, transY2);
        g2.fill(this.pArea);
        if (isOutline()) {
            g2.setStroke(plot.getOutlineStroke());
            g2.setPaint(plot.getOutlinePaint());
            g2.draw(this.pArea);
        }
        this.pArea = null;
    }

    private void addPointToArea(PlotOrientation orientation, double x, double y) {
        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) x, (int) y);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            this.pArea.addPoint((int) y, (int) x);
        }
    }

    private Shape getShape(XYPlot plot, int series, int item, PlotOrientation orientation, Point2D.Double point, Graphics2D g2) {
        Shape shape;
        if (getShapesVisible()) {
            shape = getItemShape(series, item);
            shape = ShapeUtilities.createTranslatedShape(shape, point.x, point.y);
            if (isShapesFilled()) {
                g2.fill(shape);
            } else {
                g2.draw(shape);
            }
        } else {
            shape = new Rectangle2D.Double(point.x - 2, point.y - 2, 4.0, 4.0);
        }
        return shape;
    }