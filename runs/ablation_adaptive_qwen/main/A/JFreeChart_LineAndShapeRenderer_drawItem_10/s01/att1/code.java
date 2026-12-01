public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass)
{
    if (!shouldDrawItem(dataset, row, column)) {
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    
    PlotOrientation orientation = plot.getOrientation();
    int visibleRowCount = state.getVisibleSeriesCount();
    
    Point2D currentPoint = calculateDataPoint(domainAxis, rangeAxis, dataArea, 
        plot, dataset, row, column, visibleRow, visibleRowCount);
    
    if (pass == 0) {
        drawLineSegment(g2, state, dataArea, plot, domainAxis, rangeAxis, 
            dataset, row, column, orientation, currentPoint);
    } else if (pass == 1) {
        drawItemShapeAndLabel(g2, state, plot, dataset, row, column, 
            orientation, currentPoint, getValue(dataset, row, column));
    }
}

private boolean shouldDrawItem(CategoryDataset dataset, int row, int column) {
    if (!getItemVisible(row, column)) {
        return false;
    }
    
    if (!getItemLineVisible(row, column) && !getItemShapeVisible(row, column)) {
        return false;
    }
    
    return dataset.getValue(row, column) != null;
}

private double getValue(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column).doubleValue();
}

private Point2D calculateDataPoint(CategoryAxis domainAxis, ValueAxis rangeAxis,
        Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, 
        int row, int column, int visibleRow, int visibleRowCount) {
    
    double x = this.useSeriesOffset ? 
        domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), 
            visibleRow, visibleRowCount, this.itemMargin, dataArea, 
            plot.getDomainAxisEdge()) :
        domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, 
            plot.getDomainAxisEdge());
            
    double y = rangeAxis.valueToJava2D(getValue(dataset, row, column), 
        dataArea, plot.getRangeAxisEdge());
        
    return new Point2D.Double(x, y);
}

private void drawLineSegment(Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis, 
        ValueAxis rangeAxis, CategoryDataset dataset, int row, int column, 
        PlotOrientation orientation, Point2D currentPoint) {
    
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }
    
    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }
    
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();
    
    double previousX = this.useSeriesOffset ? 
        domainAxis.getCategorySeriesMiddle(column - 1, dataset.getColumnCount(), 
            visibleRow, visibleRowCount, this.itemMargin, dataArea, 
            plot.getDomainAxisEdge()) :
        domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, 
            plot.getDomainAxisEdge());
            
    double previousY = rangeAxis.valueToJava2D(previousValue.doubleValue(), 
        dataArea, plot.getRangeAxisEdge());
    
    Line2D line = createLine(orientation, previousX, previousY, 
        currentPoint.getX(), currentPoint.getY());
        
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, 
        double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else {
        return new Line2D.Double(x0, y0, x1, y1);
    }
}

private void drawItemShapeAndLabel(Graphics2D g2, CategoryItemRendererState state,
        CategoryPlot plot, CategoryDataset dataset, int row, int column, 
        PlotOrientation orientation, Point2D point, double value) {
    
    if (getItemShapeVisible(row, column)) {
        Shape shape = getItemShape(row, column);
        Shape translatedShape = translateShape(shape, orientation, point);
        
        if (getItemShapeFilled(row, column)) {
            drawFilledShape(g2, row, column, translatedShape);
        }
        
        if (this.drawOutlines) {
            drawShapeOutline(g2, row, column, translatedShape);
        }
        
        if (isItemLabelVisible(row, column)) {
            drawItemLabel(g2, orientation, dataset, row, column, 
                point.getX(), point.getY(), (value < 0.0));
        }
    }
    
    updateCrosshairAndEntities(state, plot, dataset, row, column, point, value);
}

private Shape translateShape(Shape shape, PlotOrientation orientation, Point2D point) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, point.getY(), point.getX());
    } else {
        return ShapeUtilities.createTranslatedShape(shape, point.getX(), point.getY());
    }
}

private void drawFilledShape(Graphics2D g2, int row, int column, Shape shape) {
    if (this.useFillPaint) {
        g2.setPaint(getItemFillPaint(row, column));
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    g2.fill(shape);
}

private void drawShapeOutline(Graphics2D g2, int row, int column, Shape shape) {
    if (this.useOutlinePaint) {
        g2.setPaint(getItemOutlinePaint(row, column));
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.draw(shape);
}

private void updateCrosshairAndEntities(CategoryItemRendererState state,
        CategoryPlot plot, CategoryDataset dataset, int row, int column, 
        Point2D point, double value) {
    
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
        dataset.getRowKey(row), dataset.getColumnKey(column),
        value, datasetIndex, point.getX(), point.getY(), plot.getOrientation());
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, 
            new Rectangle2D.Double(point.getX(), point.getY(), 1, 1));
    }
}