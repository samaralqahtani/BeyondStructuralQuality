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

        EntityCollection entities = null;
        if (info != null) {
            entities = info.getOwner().getEntityCollection();
        }

        setGraphicsAttributes(graphics, series, item);

        PlotOrientation orientation = plot.getOrientation();
        RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

        double x0 = dataset.getXValue(series, item);
        double y0 = dataset.getYValue(series, item);
        double x1 = domainAxis.valueToJava2D(x0, dataArea, domainAxisLocation);
        double y1 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisLocation);

        Shape entityArea = drawShape(graphics, series, item, orientation, x1, y1, dataArea);

        if (entities != null) {
            addEntity(entities, dataset, series, item, entityArea);
        }

        if (isItemLabelVisible(series, item)) {
            drawItemLabel(graphics, orientation, dataset, series, item, x1, y1, (y1 < 0.0));
        }

        updateCrosshairValues(crosshairState, x0, y0, plot, domainAxis, rangeAxis, x1, y1, orientation);

        if (item > 0) {
            drawLine(graphics, series, item, orientation, dataset, domainAxis, rangeAxis, dataArea, x1, y1);
        }
    }

    private void setGraphicsAttributes(Graphics2D graphics, int series, int item) {
        Paint seriesPaint = getItemPaint(series, item);
        Stroke seriesStroke = getItemStroke(series, item);
        graphics.setPaint(seriesPaint);
        graphics.setStroke(seriesStroke);
    }

    private Shape drawShape(Graphics2D graphics, int series, int item, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea) {
        Shape entityArea = null;
        if (getShapesVisible()) {
            Shape shape = getItemShape(series, item);
            shape = translateShape(orientation, shape, x1, y1);
            if (shape.intersects(dataArea)) {
                graphics.setPaint(getItemPaint(series, item));
                graphics.fill(shape);
            }
            entityArea = shape;
        }
        return entityArea;
    }

    private Shape translateShape(PlotOrientation orientation, Shape shape, double x1, double y1) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
        } else {
            shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
        }
        return shape;
    }

    private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, Shape entityArea) {
        if (entityArea == null) {
            entityArea = new Rectangle2D.Double((x1 - 2), (y1 - 2), 4, 4);
        }
        String tip = null;
        XYToolTipGenerator tipGenerator = getToolTipGenerator(series, item);
        if (tipGenerator != null) {
            tip = tipGenerator.generateToolTip(dataset, series, item);
        }
        String url = null;
        XYURLGenerator urlGenerator = getURLGenerator();
        if (urlGenerator != null) {
            url = urlGenerator.generateURL(dataset, series, item);
        }
        XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tip, url);
        entities.add(entity);
    }

    private void updateCrosshairValues(CrosshairState crosshairState, double x0, double y0, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double x1, double y1, PlotOrientation orientation) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, x1, y1, orientation);
    }

    private void drawLine(Graphics2D graphics, int series, int item, PlotOrientation orientation, XYDataset dataset, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, double x1, double y1) {
        RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
        double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, (item - 1)), dataArea, domainAxisLocation);
        double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, (item - 1)), dataArea, rangeAxisLocation);

        Line2D line = null;
        if (PlotOrientation.HORIZONTAL == orientation) {
            line = new Line2D.Double(y1, x1, y2, x2);
        } else if (PlotOrientation.VERTICAL == orientation) {
            line = new Line2D.Double(x1, y1, x2, y2);
        }

        if ((line != null) && line.intersects(dataArea)) {
            graphics.setPaint(getItemPaint(series, item));
            graphics.setStroke(getItemStroke(series, item));
            graphics.draw(line);
        }
    }