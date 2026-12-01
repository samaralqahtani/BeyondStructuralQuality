public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    // do nothing if item is not visible
    if (!getItemVisible(row, column)) {
        return;
    }

    // if the dataset is not a StatisticalCategoryDataset then just revert
    // to the superclass (LineAndShapeRenderer) behaviour...
    if (!(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column, pass);
        return;
    }

    StatisticalCategoryDataset statDataset = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    DrawingContext context = createDrawingContext(state, dataArea, plot, domainAxis, 
                                                rangeAxis, dataset, row, column, 
                                                statDataset, meanValue, orientation);

    if (pass == 1) {
        drawErrorIndicators(g2, context, statDataset, row, column);
        drawShapes(g2, context, row, column);
    } else if (pass == 0) {
        drawLines(g2, context, statDataset, row, column);
    }

    if (pass == 1) {
        addEntityIfNeeded(state, context, dataset, row, column);
    }
}

private DrawingContext createDrawingContext(CategoryItemRendererState state,
                                          Rectangle2D dataArea,
                                          CategoryPlot plot,
                                          CategoryAxis domainAxis,
                                          ValueAxis rangeAxis,
                                          CategoryDataset dataset,
                                          int row,
                                          int column,
                                          StatisticalCategoryDataset statDataset,
                                          Number meanValue,
                                          PlotOrientation orientation) {
    
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();
    
    double x = calculateXCoordinate(domainAxis, dataArea, plot, dataset, 
                                   column, visibleRow, visibleRowCount);
    double y = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
                                     plot.getRangeAxisEdge());
    
    return new DrawingContext(x, y, dataArea, plot, domainAxis, rangeAxis, 
                             statDataset, orientation);
}

private double calculateXCoordinate(CategoryAxis domainAxis,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryDataset dataset,
                                  int column,
                                  int visibleRow,
                                  int visibleRowCount) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column,
                dataset.getColumnCount(),
                visibleRow, visibleRowCount,
                getItemMargin(), dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, plot.getDomainAxisEdge());
    }
}

private void drawErrorIndicators(Graphics2D g2, DrawingContext context,
                               StatisticalCategoryDataset statDataset,
                               int row, int column) {
    
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }

    ErrorBarCoordinates coords = calculateErrorBarCoordinates(context, sdv);
    
    setGraphicsPropertiesForErrorIndicators(g2, row, column);
    
    Line2D line = new Line2D.Double();
    if (context.orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorBar(g2, line, coords);
    } else {
        drawVerticalErrorBar(g2, line, coords);
    }
}

private ErrorBarCoordinates calculateErrorBarCoordinates(DrawingContext context, Number sdv) {
    RectangleEdge yAxisLocation = context.plot.getRangeAxisEdge();
    double valueDelta = sdv.doubleValue();
    
    double highVal = calculateHighValue(context, valueDelta, yAxisLocation);
    double lowVal = calculateLowValue(context, valueDelta, yAxisLocation);
    
    return new ErrorBarCoordinates(highVal, lowVal);
}

private double calculateHighValue(DrawingContext context, double valueDelta, 
                                 RectangleEdge yAxisLocation) {
    double upperBound = context.rangeAxis.getRange().getUpperBound();
    if ((context.y + valueDelta) > upperBound) {
        return context.rangeAxis.valueToJava2D(upperBound, context.dataArea, yAxisLocation);
    } else {
        return context.rangeAxis.valueToJava2D(context.y + valueDelta, 
                                               context.dataArea, yAxisLocation);
    }
}

private double calculateLowValue(DrawingContext context, double valueDelta,
                                RectangleEdge yAxisLocation) {
    double lowerBound = context.rangeAxis.getRange().getLowerBound();
    if ((context.y - valueDelta) < lowerBound) {
        return context.rangeAxis.valueToJava2D(lowerBound, context.dataArea, yAxisLocation);
    } else {
        return context.rangeAxis.valueToJava2D(context.y - valueDelta, 
                                              context.dataArea, yAxisLocation);
    }
}

private void setGraphicsPropertiesForErrorIndicators(Graphics2D g2, int row, int column) {
    if (this.errorIndicatorPaint != null) {
        g2.setPaint(this.errorIndicatorPaint);
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    
    if (this.errorIndicatorStroke != null) {
        g2.setStroke(this.errorIndicatorStroke);
    } else {
        g2.setStroke(getItemOutlineStroke(row, column));
    }
}

private void drawHorizontalErrorBar(Graphics2D g2, Line2D line, ErrorBarCoordinates coords) {
    line.setLine(coords.lowVal, coords.x, coords.highVal, coords.x);
    g2.draw(line);
    line.setLine(coords.lowVal, coords.x - 5.0d, coords.lowVal, coords.x + 5.0d);
    g2.draw(line);
    line.setLine(coords.highVal, coords.x - 5.0d, coords.highVal, coords.x + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorBar(Graphics2D g2, Line2D line, ErrorBarCoordinates coords) {
    line.setLine(coords.x, coords.lowVal, coords.x, coords.highVal);
    g2.draw(line);
    line.setLine(coords.x - 5.0d, coords.highVal, coords.x + 5.0d, coords.highVal);
    g2.draw(line);
    line.setLine(coords.x - 5.0d, coords.lowVal, coords.x + 5.0d, coords.lowVal);
    g2.draw(line);
}

private void drawShapes(Graphics2D g2, DrawingContext context, int row, int column) {
    if (!getItemShapeVisible(row, column)) {
        return;
    }

    Shape shape = getItemShape(row, column);
    if (context.orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, context.y, context.x);
    } else if (context.orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, context.x, context.y);
    }
    context.hotspot = shape;

    if (getItemShapeFilled(row, column)) {
        if (getUseFillPaint()) {
            g2.setPaint(getItemFillPaint(row, column));
        } else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.fill(shape);
    }
    
    if (getDrawOutlines()) {
        if (getUseOutlinePaint()) {
            g2.setPaint(getItemOutlinePaint(row, column));
        } else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }

    // draw the item label if there is one...
    if (isItemLabelVisible(row, column)) {
        if (context.orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, context.orientation, context.statDataset, row, column,
                    context.y, context.x, (context.y < 0.0));
        } else if (context.orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, context.orientation, context.statDataset, row, column,
                    context.x, context.y, (context.y < 0.0));
        }
    }
}

private void drawLines(Graphics2D g2, DrawingContext context,
                      StatisticalCategoryDataset statDataset,
                      int row, int column) {
    
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previous = previousValue.doubleValue();
    double x0 = calculatePreviousXCoordinate(context.domainAxis, context.dataArea, 
                                           context.plot, context.dataset, 
                                           column - 1, context.visibleRow, 
                                           context.visibleRowCount);
    double y0 = context.rangeAxis.valueToJava2D(previous, context.dataArea,
                                               context.plot.getRangeAxisEdge());

    Line2D line = createLine(context.orientation, x0, y0, context.x, context.y);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private double calculatePreviousXCoordinate(CategoryAxis domainAxis,
                                          Rectangle2D dataArea,
                                          CategoryPlot plot,
                                          CategoryDataset dataset,
                                          int column,
                                          int visibleRow,
                                          int visibleRowCount) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(
                column, dataset.getColumnCount(),
                visibleRow, visibleRowCount,
                getItemMargin(), dataArea,
                plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column,
                getColumnCount(), dataArea,
                plot.getDomainAxisEdge());
    }
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, 
                         double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else {
        return new Line2D.Double(x0, y0, x1, y1);
    }
}

private void addEntityIfNeeded(CategoryItemRendererState state, 
                              DrawingContext context,
                              CategoryDataset dataset, 
                              int row, int column) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, context.hotspot, dataset, row, column, context.x, context.y);
    }
}

// Helper classes to encapsulate related data
private static class DrawingContext {
    final double x, y;
    final Rectangle2D dataArea;
    final CategoryPlot plot;
    final CategoryAxis domainAxis;
    final ValueAxis rangeAxis;
    final StatisticalCategoryDataset statDataset;
    final PlotOrientation orientation;
    final CategoryDataset dataset;
    final int visibleRow;
    final int visibleRowCount;
    Shape hotspot;

    DrawingContext(double x, double y, Rectangle2D dataArea, CategoryPlot plot,
                   CategoryAxis domainAxis, ValueAxis rangeAxis,
                   StatisticalCategoryDataset statDataset, PlotOrientation orientation) {
        this.x = x;
        this.y = y;
        this.dataArea = dataArea;
        this.plot = plot;
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.statDataset = statDataset;
        this.orientation = orientation;
        this.dataset = null; // These would need to be passed in if needed
        this.visibleRow = 0;
        this.visibleRowCount = 0;
    }
}

private static class ErrorBarCoordinates {
    final double highVal;
    final double lowVal;
    final double x;

    ErrorBarCoordinates(double highVal, double lowVal) {
        this.highVal = highVal;
        this.lowVal = lowVal;
        this.x = 0; // This would need to be passed in if needed
    }
}