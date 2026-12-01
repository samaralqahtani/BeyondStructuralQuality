public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass)
{
    if (!shouldDrawItem(dataset, row, column, state)) {
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();
    PlotOrientation orientation = plot.getOrientation();

    DataPoint currentPoint = createDataPoint(dataset, row, column, 
            domainAxis, rangeAxis, dataArea, plot, visibleRow, visibleRowCount);

    if (pass == 0) {
        drawLineIfNeeded(g2, dataset, row, column, state, 
                domainAxis, rangeAxis, dataArea, plot, visibleRow, 
                visibleRowCount, orientation, currentPoint);
    } else if (pass == 1) {
        drawShapeAndLabel(g2, state, row, column, orientation, 
                currentPoint, dataset, plot);
    }
}

private boolean shouldDrawItem(CategoryDataset dataset, int row, int column, 
        CategoryItemRendererState state) {
    if (!getItemVisible(row, column)) {
        return false;
    }
    
    if (!getItemLineVisible(row, column) && !getItemShapeVisible(row, column)) {
        return false;
    }
    
    if (dataset.getValue(row, column) == null) {
        return false;
    }
    
    return state.getVisibleSeriesIndex(row) >= 0;
}

private DataPoint createDataPoint(CategoryDataset dataset, int row, int column,
        CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, 
        CategoryPlot plot, int visibleRow, int visibleRowCount) {
    
    double x = calculateXCoordinate(domainAxis, dataArea, plot, column, 
            dataset.getColumnCount(), visibleRow, visibleRowCount);
    double value = dataset.getValue(row, column).doubleValue();
    double y = rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
    
    return new DataPoint(x, y, value);
}

private double calculateXCoordinate(CategoryAxis domainAxis, Rectangle2D dataArea, 
        CategoryPlot plot, int column, int columnCount, int visibleRow, int visibleRowCount) {
    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, columnCount, 
                visibleRow, visibleRowCount, this.itemMargin, dataArea, 
                plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), 
                dataArea, plot.getDomainAxisEdge());
    }
}

private void drawLineIfNeeded(Graphics2D g2, CategoryDataset dataset, int row, int column,
        CategoryItemRendererState state, CategoryAxis domainAxis, ValueAxis rangeAxis,
        Rectangle2D dataArea, CategoryPlot plot, int visibleRow, int visibleRowCount,
        PlotOrientation orientation, DataPoint currentPoint) {
    
    if (!getItemLineVisible(row, column)) {
        return;
    }
    
    if (column == 0) {
        return;
    }
    
    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }
    
    DataPoint previousPoint = createPreviousDataPoint(dataset, row, column - 1,
            domainAxis, rangeAxis, dataArea, plot, visibleRow, visibleRowCount, previousValue);
    
    Line2D line = createLine(orientation, previousPoint, currentPoint);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private DataPoint createPreviousDataPoint(CategoryDataset dataset, int row, int column,
        CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, 
        CategoryPlot plot, int visibleRow, int visibleRowCount, Number value) {
    
    double x = calculateXCoordinate(domainAxis, dataArea, plot, column,
            dataset.getColumnCount(), visibleRow, visibleRowCount);
    double y = rangeAxis.valueToJava2D(value.doubleValue(), dataArea, 
            plot.getRangeAxisEdge());
    
    return new DataPoint(x, y, value.doubleValue());
}

private Line2D createLine(PlotOrientation orientation, DataPoint p0, DataPoint p1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(p0.y, p0.x, p1.y, p1.x);
    } else {
        return new Line2D.Double(p0.x, p0.y, p1.x, p1.y);
    }
}

private void drawShapeAndLabel(Graphics2D g2, CategoryItemRendererState state, 
        int row, int column, PlotOrientation orientation, DataPoint point, 
        CategoryDataset dataset, CategoryPlot plot) {
    
    Shape shape = getItemShape(row, column);
    shape = translateShape(shape, orientation, point.x, point.y);
    
    if (getItemShapeVisible(row, column)) {
        fillShapeIfNeeded(g2, row, column, shape);
        drawShapeOutlineIfNeeded(g2, row, column, shape);
    }
    
    drawItemLabelIfVisible(g2, state, row, column, orientation, point, dataset);
    updateCrosshairs(state, dataset, row, column, point, plot);
    addEntityIfRequired(state, dataset, row, column, shape);
}

private Shape translateShape(Shape shape, PlotOrientation orientation, double x, double y) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    }
}

private void fillShapeIfNeeded(Graphics2D g2, int row, int column, Shape shape) {
    if (!getItemShapeFilled(row, column)) {
        return;
    }
    
    if (this.useFillPaint) {
        g2.setPaint(getItemFillPaint(row, column));
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    g2.fill(shape);
}

private void drawShapeOutlineIfNeeded(Graphics2D g2, int row, int column, Shape shape) {
    if (!this.drawOutlines) {
        return;
    }
    
    if (this.useOutlinePaint) {
        g2.setPaint(getItemOutlinePaint(row, column));
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.draw(shape);
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryItemRendererState state,
        int row, int column, PlotOrientation orientation, DataPoint point, 
        CategoryDataset dataset) {
    
    if (!isItemLabelVisible(row, column)) {
        return;
    }
    
    boolean isNegative = point.value < 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column, point.y, point.x, isNegative);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column, point.x, point.y, isNegative);
    }
}

private void updateCrosshairs(CategoryItemRendererState state, CategoryDataset dataset,
        int row, int column, DataPoint point, CategoryPlot plot) {
    
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column),
            point.value, datasetIndex, point.x, point.y, plot.getOrientation());
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset,
        int row, int column, Shape shape) {
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}

private static class DataPoint {
    final double x;
    final double y;
    final double value;
    
    DataPoint(double x, double y, double value) {
        this.x = x;
        this.y = y;
        this.value = value;
    }
}