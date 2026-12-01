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
    double x1 = calculateXCoordinate(domainAxis, dataArea, column, 
                                     dataset.getColumnCount(), visibleRow, 
                                     visibleRowCount, plot.getDomainAxisEdge());
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        Number sdv = statDataset.getStdDevValue(row, column);
        if (sdv != null) {
            drawErrorIndicators(g2, state, dataArea, plot, rangeAxis, 
                               orientation, x1, meanValue.doubleValue(), 
                               sdv.doubleValue());
        }
        
        Shape hotspot = null;
        if (getItemShapeVisible(row, column)) {
            hotspot = drawShape(g2, state, dataset, row, column, 
                               orientation, x1, y1, meanValue.doubleValue());
        }
        
        // add an item entity, if this information is being collected
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addEntity(entities, hotspot, dataset, row, column, x1, y1);
        }
    }
    else if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, statDataset, row, column, domainAxis, rangeAxis, 
                 dataArea, plot, orientation, x1, y1);
    }
}

private double calculateXCoordinate(CategoryAxis domainAxis, 
                                   Rectangle2D dataArea, 
                                   int column, 
                                   int columnCount, 
                                   int visibleRow, 
                                   int visibleRowCount, 
                                   RectangleEdge edge) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, columnCount,
                visibleRow, visibleRowCount, getItemMargin(), dataArea, edge);
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, edge);
    }
}

private void drawErrorIndicators(Graphics2D g2, 
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                PlotOrientation orientation,
                                double x1,
                                double meanValue,
                                double stdDevValue) {
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double highVal = calculateHighValue(rangeAxis, meanValue, stdDevValue);
    double lowVal = calculateLowValue(rangeAxis, meanValue, stdDevValue);

    // Set paint
    if (this.errorIndicatorPaint != null) {
        g2.setPaint(this.errorIndicatorPaint);
    } else {
        g2.setPaint(getItemPaint(state.getRow(), state.getColumn()));
    }
    
    // Set stroke
    if (this.errorIndicatorStroke != null) {
        g2.setStroke(this.errorIndicatorStroke);
    } else {
        g2.setStroke(getItemOutlineStroke(state.getRow(), state.getColumn()));
    }
    
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorIndicators(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorIndicators(g2, line, x1, lowVal, highVal);
    }
}

private double calculateHighValue(ValueAxis rangeAxis, 
                                  double meanValue, 
                                  double stdDevValue) {
    double upperBound = rangeAxis.getRange().getUpperBound();
    double candidateValue = meanValue + stdDevValue;
    if (candidateValue > upperBound) {
        return rangeAxis.valueToJava2D(upperBound, getDataArea(), 
                                       rangeAxis.getRangeAxisEdge());
    } else {
        return rangeAxis.valueToJava2D(candidateValue, getDataArea(), 
                                      rangeAxis.getRangeAxisEdge());
    }
}

private double calculateLowValue(ValueAxis rangeAxis, 
                                double meanValue, 
                                double stdDevValue) {
    double lowerBound = rangeAxis.getRange().getLowerBound();
    double candidateValue = meanValue - stdDevValue;
    if (candidateValue < lowerBound) {
        return rangeAxis.valueToJava2D(lowerBound, getDataArea(), 
                                      rangeAxis.getRangeAxisEdge());
    } else {
        return rangeAxis.valueToJava2D(candidateValue, getDataArea(), 
                                      rangeAxis.getRangeAxisEdge());
    }
}

private void drawHorizontalErrorIndicators(Graphics2D g2, 
                                          Line2D line, 
                                          double lowVal, 
                                          double highVal, 
                                          double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorIndicators(Graphics2D g2, 
                                        Line2D line, 
                                        double x1, 
                                        double lowVal, 
                                        double highVal) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private Shape drawShape(Graphics2D g2,
                       CategoryItemRendererState state,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       PlotOrientation orientation,
                       double x1,
                       double y1,
                       double meanValue) {
    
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
                    y1, x1, (meanValue < 0.0));
        } else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, dataset, row, column,
                    x1, y1, (meanValue < 0.0));
        }
    }
    
    return shape;
}

private void drawLine(Graphics2D g2,
                     StatisticalCategoryDataset statDataset,
                     int row,
                     int column,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     PlotOrientation orientation,
                     double x1,
                     double y1) {
    
    if (column != 0) {
        Number previousValue = statDataset.getValue(row, column - 1);
        if (previousValue != null) {
            double previous = previousValue.doubleValue();
            double x0 = calculateXCoordinate(domainAxis, dataArea, 
                                            column - 1, 
                                            statDataset.getColumnCount(), 
                                            state.getVisibleSeriesIndex(row), 
                                            state.getVisibleSeriesCount(), 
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
    }
}