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

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    int visibleRowCount = state.getVisibleSeriesCount();

    StatisticalCategoryDataset statDataset
            = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }
    PlotOrientation orientation = plot.getOrientation();

    // current data point...
    double x1;
    if (getUseSeriesOffset()) {
        x1 = domainAxis.getCategorySeriesMiddle(column,
                dataset.getColumnCount(),
                visibleRow, visibleRowCount,
                getItemMargin(), dataArea, plot.getDomainAxisEdge());
    }
    else {
        x1 = domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, plot.getDomainAxisEdge());
    }
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicators(g2, statDataset, row, column, x1, y1, 
                           dataArea, rangeAxis, plot, orientation);
        Shape hotspot = drawShapes(g2, statDataset, row, column, x1, y1, 
                                  meanValue, orientation);
        addEntityIfNeeded(state, hotspot, dataset, row, column, x1, y1);
    }
    else if (pass == 0) {
        drawLines(g2, statDataset, row, column, x1, y1, dataArea, 
                 domainAxis, rangeAxis, plot, orientation);
    }
}

private void drawErrorIndicators(Graphics2D g2, StatisticalCategoryDataset statDataset,
                                int row, int column, double x1, double y1,
                                Rectangle2D dataArea, ValueAxis rangeAxis,
                                CategoryPlot plot, PlotOrientation orientation) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double valueDelta = sdv.doubleValue();
    double highVal = calculateHighValue(rangeAxis, meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
    double lowVal = calculateLowValue(rangeAxis, meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);

    Paint paint = (this.errorIndicatorPaint != null) ? this.errorIndicatorPaint : getItemPaint(row, column);
    g2.setPaint(paint);
    
    Stroke stroke = (this.errorIndicatorStroke != null) ? this.errorIndicatorStroke : getItemOutlineStroke(row, column);
    g2.setStroke(stroke);

    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorIndicators(g2, line, lowVal, highVal, x1);
    }
    else {
        drawVerticalErrorIndicators(g2, line, lowVal, highVal, x1);
    }
}

private double calculateHighValue(ValueAxis rangeAxis, double highValue, Rectangle2D dataArea, RectangleEdge yAxisLocation) {
    if (highValue > rangeAxis.getRange().getUpperBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), dataArea, yAxisLocation);
    }
    return rangeAxis.valueToJava2D(highValue, dataArea, yAxisLocation);
}

private double calculateLowValue(ValueAxis rangeAxis, double lowValue, Rectangle2D dataArea, RectangleEdge yAxisLocation) {
    if (lowValue < rangeAxis.getRange().getLowerBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), dataArea, yAxisLocation);
    }
    return rangeAxis.valueToJava2D(lowValue, dataArea, yAxisLocation);
}

private void drawHorizontalErrorIndicators(Graphics2D g2, Line2D line, double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorIndicators(Graphics2D g2, Line2D line, double lowVal, double highVal, double x1) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private Shape drawShapes(Graphics2D g2, StatisticalCategoryDataset statDataset,
                        int row, int column, double x1, double y1,
                        Number meanValue, PlotOrientation orientation) {
    if (!getItemShapeVisible(row, column)) {
        return null;
    }
    
    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
    }

    if (getItemShapeFilled(row, column)) {
        Paint fillPaint = getUseFillPaint() ? getItemFillPaint(row, column) : getItemPaint(row, column);
        g2.setPaint(fillPaint);
        g2.fill(shape);
    }
    
    if (getDrawOutlines()) {
        Paint outlinePaint = getUseOutlinePaint() ? getItemOutlinePaint(row, column) : getItemPaint(row, column);
        g2.setPaint(outlinePaint);
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
    
    if (isItemLabelVisible(row, column)) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, orientation, statDataset, row, column,
                    y1, x1, (meanValue.doubleValue() < 0.0));
        }
        else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, statDataset, row, column,
                    x1, y1, (meanValue.doubleValue() < 0.0));
        }
    }
    
    return shape;
}

private void drawLines(Graphics2D g2, StatisticalCategoryDataset statDataset,
                      int row, int column, double x1, double y1,
                      Rectangle2D dataArea, CategoryAxis domainAxis,
                      ValueAxis rangeAxis, CategoryPlot plot,
                      PlotOrientation orientation) {
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previous = previousValue.doubleValue();
    double x0 = calculatePreviousX(domainAxis, column, statDataset.getColumnCount(), 
                                   row, state.getVisibleSeriesCount(), dataArea, plot);
    double y0 = rangeAxis.valueToJava2D(previous, dataArea, plot.getRangeAxisEdge());

    Line2D line = createLine(orientation, x0, y0, x1, y1);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private double calculatePreviousX(CategoryAxis domainAxis, int column, int columnCount,
                                 int visibleRow, int visibleRowCount,
                                 Rectangle2D dataArea, CategoryPlot plot) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column - 1, columnCount,
                visibleRow, visibleRowCount, getItemMargin(), dataArea,
                plot.getDomainAxisEdge());
    }
    return domainAxis.getCategoryMiddle(column - 1, getColumnCount(), 
                                       dataArea, plot.getDomainAxisEdge());
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    return new Line2D.Double(x0, y0, x1, y1);
}

private void addEntityIfNeeded(CategoryItemRendererState state, Shape hotspot,
                              CategoryDataset dataset, int row, int column,
                              double x, double y) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x, y);
    }
}