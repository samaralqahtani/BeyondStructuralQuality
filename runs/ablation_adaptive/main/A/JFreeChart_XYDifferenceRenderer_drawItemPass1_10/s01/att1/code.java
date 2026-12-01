protected void drawItemPass1(Graphics2D graphics,
                                 Rectangle2D dataArea,
                                 PlotRenderingInfo info,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 XYDataset dataset,
                                 int series,
                                 int item,
                                 CrosshairState crosshairState) {

        EntityCollection entities = getEntities(info);
        setGraphicsProperties(graphics, series, item);
        PlotOrientation orientation = plot.getOrientation();
        RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

        double x0 = dataset.getXValue(series, item);
        double y0 = dataset.getYValue(series, item);
        double x1 = domainAxis.valueToJava2D(x0, dataArea, domainAxisLocation);
        double y1 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisLocation);

        Shape entityArea = drawShape(graphics, series, item, orientation, x1, y1, dataArea);
        addEntity(entities, entityArea, dataset, series, item);
        drawItemLabel(graphics, orientation, dataset, series, item, x1, y1);
        updateCrosshairValues(crosshairState, x0, y0, plot, domainAxis, rangeAxis, x1, y1, orientation);
        drawLine(graphics, series, item, orientation, x1, y1, dataArea, domainAxis, rangeAxis, plot, dataset);
    }

    private EntityCollection getEntities(PlotRenderingInfo info) {
        return info != null ? info.getOwner().getEntityCollection() : null;
    }

    private void setGraphicsProperties(Graphics2D graphics, int series, int item) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
    }

    private Shape drawShape(Graphics2D graphics, int series, int item, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea) {
        Shape entityArea = null;
        if (getShapesVisible()) {
            Shape shape = getItemShape(series, item);
            shape = ShapeUtilities.createTranslatedShape(shape, orientation == PlotOrientation.HORIZONTAL ? y1 : x1, orientation == PlotOrientation.HORIZONTAL ? x1 : y1);
            if (shape.intersects(dataArea)) {
                graphics.fill(shape);
            }
            entityArea = shape;
        }
        return entityArea;
    }

    private void addEntity(EntityCollection entities, Shape entityArea, XYDataset dataset, int series, int item) {
        if (entities != null) {
            if (entityArea == null) {
                entityArea = new Rectangle2D.Double(x1 - 2, y1 - 2, 4, 4);
            }
            String tip = getToolTipGenerator(series, item) != null ? getToolTipGenerator(series, item).generateToolTip(dataset, series, item) : null;
            String url = getURLGenerator() != null ? getURLGenerator().generateURL(dataset, series, item) : null;
            entities.add(new XYItemEntity(entityArea, dataset, series, item, tip, url));
        }
    }

    private void drawItemLabel(Graphics2D graphics, PlotOrientation orientation, XYDataset dataset, int series, int item, double x1, double y1) {
        if (isItemLabelVisible(series, item)) {
            drawItemLabel(graphics, orientation, dataset, series, item, x1, y1, y1 < 0.0);
        }
    }

    private void updateCrosshairValues(CrosshairState crosshairState, double x0, double y0, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double x1, double y1, PlotOrientation orientation) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, x1, y1, orientation);
    }

    private void drawLine(Graphics2D graphics, int series, int item, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea, ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot, XYDataset dataset) {
        if (item == 0) {
            return;
        }

        double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, item - 1), dataArea, plot.getDomainAxisEdge());
        double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, item - 1), dataArea, plot.getRangeAxisEdge());

        Line2D line = null;
        if (orientation == PlotOrientation.HORIZONTAL) {
            line = new Line2D.Double(y1, x1, y2, x2);
        } else if (orientation == PlotOrientation.VERTICAL) {
            line = new Line2D.Double(x1, y1, x2, y2);
        }

        if (line != null && line.intersects(dataArea)) {
            graphics.draw(line);
        }
    }