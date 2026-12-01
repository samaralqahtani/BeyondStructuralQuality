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

    // Get common values
    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    int visibleRowCount = state.getVisibleSeriesCount();
    PlotOrientation orientation = plot.getOrientation();

    // Calculate coordinates
    double x1 = calculateXCoordinate(domainAxis, dataArea, plot, dataset, 
                                     column, visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        drawStandardDeviationLines(g2, statDataset, row, column, 
                                  meanValue, rangeAxis, dataArea, plot, 
                                  x1, y1, orientation);
        Shape hotspot = drawMeanShape(g2, state, dataset, row, column, 
                                     meanValue, x1, y1, orientation);
        collectEntities(state, hotspot, dataset, row, column, x1, y1);
    } else if (pass == 0) {
        drawConnectingLine(g2, statDataset, row, column, meanValue,
                          rangeAxis, domainAxis, dataArea, plot, 
                          x1, y1, visibleRow, visibleRowCount, orientation);
    }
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

private void drawStandardDeviationLines(Graphics2D g2,
                                       StatisticalCategoryDataset statDataset,
                                       int row,
                                       int column,
                                       Number meanValue,
                                       ValueAxis rangeAxis,
                                       Rectangle2D dataArea,
                                       CategoryPlot plot,
                                       double x1,
                                       double y1,
                                       PlotOrientation orientation) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }

    // Calculate high and low values
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double valueDelta = sdv.doubleValue();
    
    double highVal = calculateHighValue(meanValue, valueDelta, rangeAxis, dataArea, yAxisLocation);
    double lowVal = calculateLowValue(meanValue, valueDelta, rangeAxis, dataArea, yAxisLocation);

    // Set drawing properties
    setDrawingProperties(g2, row, column);

    // Draw lines
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorLines(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorLines(g2, line, x1, lowVal, highVal);
    }
}

private double calculateHighValue(Number meanValue, double valueDelta,
                                 ValueAxis rangeAxis, Rectangle2D dataArea,
                                 RectangleEdge yAxisLocation) {
    if ((meanValue.doubleValue() + valueDelta) > rangeAxis.getRange().getUpperBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), 
                                     dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, 
                                     dataArea, yAxisLocation);
    }
}

private double calculateLowValue(Number meanValue, double valueDelta,
                                ValueAxis rangeAxis, Rectangle2D dataArea,
                                RectangleEdge yAxisLocation) {
    if ((meanValue.doubleValue() - valueDelta) < rangeAxis.getRange().getLowerBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), 
                                     dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, 
                                      dataArea, yAxisLocation);
    }
}

private void setDrawingProperties(Graphics2D g2, int row, int column) {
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

private void drawHorizontalErrorLines(Graphics2D g2, Line2D line, 
                                     double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorLines(Graphics2D g2, Line2D line, 
                                   double x1, double lowVal, double highVal) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private Shape drawMeanShape(Graphics2D g2,
                           CategoryItemRendererState state,
                           CategoryDataset dataset,
                           int row,
                           int column,
                           Number meanValue,
                           double x1,
                           double y1,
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

    // draw the item label if there is one...
    if (isItemLabelVisible(row, column)) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, orientation, dataset, row, column,
                    y1, x1, (meanValue.doubleValue() < 0.0));
        } else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, dataset, row, column,
                    x1, y1, (meanValue.doubleValue() < 0.0));
        }
    }

    return shape;
}

private void drawConnectingLine(Graphics2D g2,
                               StatisticalCategoryDataset statDataset,
                               int row,
                               int column,
                               Number meanValue,
                               ValueAxis rangeAxis,
                               CategoryAxis domainAxis,
                               Rectangle2D dataArea,
                               CategoryPlot plot,
                               double x1,
                               double y1,
                               int visibleRow,
                               int visibleRowCount,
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
    double x0 = calculateXCoordinate(domainAxis, dataArea, plot, statDataset, 
                                   column - 1, visibleRow, visibleRowCount);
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

private void collectEntities(CategoryItemRendererState state,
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