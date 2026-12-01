public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass)
{
    if (!shouldDrawItem(dataset, row, column, state)) {
        return;
    }

    DrawingContext context = createDrawingContext(g2, state, dataArea, plot, 
        domainAxis, rangeAxis, dataset, row, column);

    if (pass == 0) {
        drawLineSegment(context, dataset, row, column);
    } else if (pass == 1) {
        drawShapeAndLabel(context, dataset, row, column);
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

private DrawingContext createDrawingContext(Graphics2D g2, CategoryItemRendererState state,
                                          Rectangle2D dataArea, CategoryPlot plot,
                                          CategoryAxis domainAxis, ValueAxis rangeAxis,
                                          CategoryDataset dataset, int row, int column) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();
    PlotOrientation orientation = plot.getOrientation();
    
    double x = calculateXCoordinate(domainAxis, dataArea, plot, dataset, 
                                   column, visibleRow, visibleRowCount);
    double y = rangeAxis.valueToJava2D(dataset.getValue(row, column).doubleValue(), 
                                      dataArea, plot.getRangeAxisEdge());
    
    return new DrawingContext(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                             dataset, row, column, x, y, orientation, visibleRow, 
                             visibleRowCount);
}

private double calculateXCoordinate(CategoryAxis domainAxis, Rectangle2D dataArea,
                                 CategoryPlot plot, CategoryDataset dataset,
                                 int column, int visibleRow, int visibleRowCount) {
    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), 
                                                 visibleRow, visibleRowCount,
                                                 this.itemMargin, dataArea, 
                                                 plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), 
                                          dataArea, plot.getDomainAxisEdge());
    }
}

private void drawLineSegment(DrawingContext context, CategoryDataset dataset, 
                           int row, int column) {
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }
    
    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }
    
    double previous = previousValue.doubleValue();
    double x0 = calculateXCoordinate(context.domainAxis, context.dataArea, 
                                   context.plot, context.dataset, column - 1, 
                                   context.visibleRow, context.visibleRowCount);
    double y0 = context.rangeAxis.valueToJava2D(previous, context.dataArea,
                                               context.plot.getRangeAxisEdge());
    
    Line2D line = createLine(context.orientation, x0, y0, context.x, context.y);
    context.g2.setPaint(getItemPaint(row, column));
    context.g2.setStroke(getItemStroke(row, column));
    context.g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, 
                        double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else {
        return new Line2D.Double(x0, y0, x1, y1);
    }
}

private void drawShapeAndLabel(DrawingContext context, CategoryDataset dataset, 
                             int row, int column) {
    Shape shape = getItemShape(row, column);
    shape = translateShape(shape, context.orientation, context.x, context.y);
    
    if (getItemShapeVisible(row, column)) {
        drawShape(context, shape, row, column);
    }
    
    if (isItemLabelVisible(row, column)) {
        drawItemLabel(context.g2, context.orientation, dataset, row, column, 
                     context.x, context.y, 
                     dataset.getValue(row, column).doubleValue() < 0.0);
    }
    
    updateCrosshairAndEntities(context, dataset, row, column, shape);
}

private Shape translateShape(Shape shape, PlotOrientation orientation, 
                           double x, double y) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    }
}

private void drawShape(DrawingContext context, Shape shape, int row, int column) {
    if (getItemShapeFilled(row, column)) {
        if (this.useFillPaint) {
            context.g2.setPaint(getItemFillPaint(row, column));
        } else {
            context.g2.setPaint(getItemPaint(row, column));
        }
        context.g2.fill(shape);
    }
    
    if (this.drawOutlines) {
        if (this.useOutlinePaint) {
            context.g2.setPaint(getItemOutlinePaint(row, column));
        } else {
            context.g2.setPaint(getItemPaint(row, column));
        }
        context.g2.setStroke(getItemOutlineStroke(row, column));
        context.g2.draw(shape);
    }
}

private void updateCrosshairAndEntities(DrawingContext context, CategoryDataset dataset, 
                                      int row, int column, Shape shape) {
    int datasetIndex = context.plot.indexOf(dataset);
    updateCrosshairValues(context.state.getCrosshairState(),
                         dataset.getRowKey(row), dataset.getColumnKey(column),
                         dataset.getValue(row, column).doubleValue(), 
                         datasetIndex, context.x, context.y, context.orientation);
    
    EntityCollection entities = context.state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}

private static class DrawingContext {
    final Graphics2D g2;
    final CategoryItemRendererState state;
    final Rectangle2D dataArea;
    final CategoryPlot plot;
    final CategoryAxis domainAxis;
    final ValueAxis rangeAxis;
    final CategoryDataset dataset;
    final int row;
    final int column;
    final double x;
    final double y;
    final PlotOrientation orientation;
    final int visibleRow;
    final int visibleRowCount;
    
    DrawingContext(Graphics2D g2, CategoryItemRendererState state,
                  Rectangle2D dataArea, CategoryPlot plot,
                  CategoryAxis domainAxis, ValueAxis rangeAxis,
                  CategoryDataset dataset, int row, int column,
                  double x, double y, PlotOrientation orientation,
                  int visibleRow, int visibleRowCount) {
        this.g2 = g2;
        this.state = state;
        this.dataArea = dataArea;
        this.plot = plot;
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.dataset = dataset;
        this.row = row;
        this.column = column;
        this.x = x;
        this.y = y;
        this.orientation = orientation;
        this.visibleRow = visibleRow;
        this.visibleRowCount = visibleRowCount;
    }
}