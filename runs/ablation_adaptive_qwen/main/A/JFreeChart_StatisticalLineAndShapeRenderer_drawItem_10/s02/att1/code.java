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
    double x1 = calculateXCoordinate(domainAxis, dataArea, column, 
            dataset.getColumnCount(), visibleRow, visibleRowCount, 
            plot.getDomainAxisEdge());
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    // Draw based on pass
    switch (pass) {
        case 0:
            drawLineSegment(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                           statDataset, row, column, x1, y1, orientation);
            break;
        case 1:
            drawErrorIndicators(g2, dataArea, plot, rangeAxis, statDataset, 
                               row, column, x1, y1, meanValue, orientation);
            Shape hotspot = drawShapes(g2, dataArea, plot, statDataset, 
                                      row, column, x1, y1, meanValue, orientation);
            drawItemLabels(g2, dataArea, plot, statDataset, row, column, 
                          x1, y1, meanValue, orientation);
            addEntityIfRequired(state, hotspot, dataset, row, column, x1, y1);
            break;
    }
}

private double calculateXCoordinate(CategoryAxis domainAxis, 
                                   Rectangle2D dataArea, 
                                   int column, 
                                   int columnCount, 
                                   int visibleRow, 
                                   int visibleRowCount, 
                                   RectangleEdge domainAxisEdge) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column,
                columnCount,
                visibleRow, visibleRowCount,
                getItemMargin(), dataArea, domainAxisEdge);
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, domainAxisEdge);
    }
}

private void drawLineSegment(Graphics2D g2,
                            CategoryItemRendererState state,
                            Rectangle2D dataArea,
                            CategoryPlot plot,
                            CategoryAxis domainAxis,
                            ValueAxis rangeAxis,
                            StatisticalCategoryDataset statDataset,
                            int row,
                            int column,
                            double x1,
                            double y1,
                            PlotOrientation orientation) {
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    // previous data point...
    double previous = previousValue.doubleValue();
    int visibleRowCount = state.getVisibleSeriesCount();
    int visibleRow = state.getVisibleSeriesIndex(row);
    
    double x0 = calculateXCoordinate(domainAxis, dataArea, column - 1, 
            statDataset.getColumnCount(), visibleRow, visibleRowCount, 
            plot.getDomainAxisEdge());
    double y0 = rangeAxis.valueToJava2D(previous, dataArea,
            plot.getRangeAxisEdge());

    Line2D line = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(y0, x0, y1, x1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        line = new Line2D.Double(x0, y0, x1, y1);
    }
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void drawErrorIndicators(Graphics2D g2,
                               Rectangle2D dataArea,
                               CategoryPlot plot,
                               ValueAxis rangeAxis,
                               StatisticalCategoryDataset statDataset,
                               int row,
                               int column,
                               double x1,
                               double y1,
                               Number meanValue,
                               PlotOrientation orientation) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double valueDelta = sdv.doubleValue();
    
    double highVal = calculateHighValue(rangeAxis, meanValue, valueDelta);
    double lowVal = calculateLowValue(rangeAxis, meanValue, valueDelta);

    setGraphicsForErrorIndicator(g2, row, column);
    
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorLines(g2, line, lowVal, highVal, x1);
    } else {  // PlotOrientation.VERTICAL
        drawVerticalErrorLines(g2, line, x1, lowVal, highVal);
    }
}

private double calculateHighValue(ValueAxis rangeAxis, Number meanValue, double valueDelta) {
    if ((meanValue.doubleValue() + valueDelta) > rangeAxis.getRange().getUpperBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), 
                new Rectangle2D.Double(), RectangleEdge.LEFT);
    } else {
        return rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, 
                new Rectangle2D.Double(), RectangleEdge.LEFT);
    }
}

private double calculateLowValue(ValueAxis rangeAxis, Number meanValue, double valueDelta) {
    if ((meanValue.doubleValue() - valueDelta) < rangeAxis.getRange().getLowerBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), 
                new Rectangle2D.Double(), RectangleEdge.LEFT);
    } else {
        return rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, 
                new Rectangle2D.Double(), RectangleEdge.LEFT);
    }
}

private void setGraphicsForErrorIndicator(Graphics2D g2, int row, int column) {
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

private void drawHorizontalErrorLines(Graphics2D g2, Line2D line, double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorLines(Graphics2D g2, Line2D line, double x1, double lowVal, double highVal) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private Shape drawShapes(Graphics2D g2,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        StatisticalCategoryDataset statDataset,
                        int row,
                        int column,
                        double x1,
                        double y1,
                        Number meanValue,
                        PlotOrientation orientation) {
    if (!getItemShapeVisible(row, column)) {
        return null;
    }

    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
    }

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
    
    return shape;
}

private void drawItemLabels(Graphics2D g2,
                           Rectangle2D dataArea,
                           CategoryPlot plot,
                           StatisticalCategoryDataset statDataset,
                           int row,
                           int column,
                           double x1,
                           double y1,
                           Number meanValue,
                           PlotOrientation orientation) {
    if (!isItemLabelVisible(row, column)) {
        return;
    }
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, statDataset, row, column,
                y1, x1, (meanValue.doubleValue() < 0.0));
    } else if (orientation == PlotOrientation.VERTICAL) {
        drawItemLabel(g2, orientation, statDataset, row, column,
                x1, y1, (meanValue.doubleValue() < 0.0));
    }
}

private void addEntityIfRequired(CategoryItemRendererState state, 
                                 Shape hotspot, 
                                 CategoryDataset dataset, 
                                 int row, 
                                 int column, 
                                 double x1, 
                                 double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x1, y1);
    }
}