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

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateXCoordinate(domainAxis, dataArea, column, 
                                     dataset.getColumnCount(), visibleRow, 
                                     state.getVisibleSeriesCount(), 
                                     plot.getDomainAxisEdge());
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicators(g2, statDataset, row, column, x1, y1, 
                          meanValue.doubleValue(), rangeAxis, dataArea, 
                          plot.getRangeAxisEdge(), orientation);
        drawShapes(g2, state, dataset, row, column, x1, y1, orientation);
        addEntityIfRequired(state, dataset, row, column, x1, y1);
    } else if (pass == 0) {
        drawLines(g2, state, statDataset, row, column, x1, y1, domainAxis, 
                 dataArea, rangeAxis, plot, orientation);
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
        return domainAxis.getCategorySeriesMiddle(column, columnCount,
                visibleRow, visibleRowCount,
                getItemMargin(), dataArea, domainAxisEdge);
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, domainAxisEdge);
    }
}

private void drawErrorIndicators(Graphics2D g2,
                                StatisticalCategoryDataset statDataset,
                                int row,
                                int column,
                                double x1,
                                double y1,
                                double meanValue,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                RectangleEdge yAxisLocation,
                                PlotOrientation orientation) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }

    double valueDelta = sdv.doubleValue();
    double highVal = calculateHighValue(meanValue, valueDelta, rangeAxis, dataArea, yAxisLocation);
    double lowVal = calculateLowValue(meanValue, valueDelta, rangeAxis, dataArea, yAxisLocation);

    setGraphicsPropertiesForErrorIndicators(g2, row, column);
    
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorIndicator(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorIndicator(g2, line, lowVal, highVal, x1);
    }
}

private double calculateHighValue(double meanValue, 
                                 double valueDelta, 
                                 ValueAxis rangeAxis, 
                                 Rectangle2D dataArea, 
                                 RectangleEdge yAxisLocation) {
    double upperBound = rangeAxis.getRange().getUpperBound();
    if ((meanValue + valueDelta) > upperBound) {
        return rangeAxis.valueToJava2D(upperBound, dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(meanValue + valueDelta, dataArea, yAxisLocation);
    }
}

private double calculateLowValue(double meanValue, 
                                double valueDelta, 
                                ValueAxis rangeAxis, 
                                Rectangle2D dataArea, 
                                RectangleEdge yAxisLocation) {
    double lowerBound = rangeAxis.getRange().getLowerBound();
    if ((meanValue - valueDelta) < lowerBound) {
        return rangeAxis.valueToJava2D(lowerBound, dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(meanValue - valueDelta, dataArea, yAxisLocation);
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

private void drawHorizontalErrorIndicator(Graphics2D g2, Line2D line, 
                                         double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorIndicator(Graphics2D g2, Line2D line, 
                                       double lowVal, double highVal, double x1) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private void drawShapes(Graphics2D g2, 
                       CategoryItemRendererState state,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       double x1,
                       double y1,
                       PlotOrientation orientation) {
    if (!getItemShapeVisible(row, column)) {
        return;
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
                    y1, x1, (dataset.getValue(row, column).doubleValue() < 0.0));
        } else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, dataset, row, column,
                    x1, y1, (dataset.getValue(row, column).doubleValue() < 0.0));
        }
    }
}

private void drawLines(Graphics2D g2,
                      CategoryItemRendererState state,
                      StatisticalCategoryDataset statDataset,
                      int row,
                      int column,
                      double x1,
                      double y1,
                      CategoryAxis domainAxis,
                      Rectangle2D dataArea,
                      ValueAxis rangeAxis,
                      CategoryPlot plot,
                      PlotOrientation orientation) {
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previous = previousValue.doubleValue();
    double x0 = calculateXCoordinate(domainAxis, dataArea, column - 1,
            statDataset.getColumnCount(), state.getVisibleSeriesIndex(row),
            state.getVisibleSeriesCount(), plot.getDomainAxisEdge());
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

private void addEntityIfRequired(CategoryItemRendererState state,
                                CategoryDataset dataset,
                                int row,
                                int column,
                                double x1,
                                double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, null, dataset, row, column, x1, y1);
    }
}