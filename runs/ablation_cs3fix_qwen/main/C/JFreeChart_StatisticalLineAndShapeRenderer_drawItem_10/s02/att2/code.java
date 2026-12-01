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
    double x1 = calculateXCoordinate(domainAxis, dataArea, plot, 
                                     column, dataset.getColumnCount(), 
                                     visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        Number sdv = statDataset.getStdDevValue(row, column);
        if (sdv != null) {
            drawErrorIndicators(g2, statDataset, row, column, 
                               meanValue.doubleValue(), sdv.doubleValue(),
                               x1, y1, dataArea, rangeAxis, plot, orientation);
        }
        
        Shape hotspot = null;
        if (getItemShapeVisible(row, column)) {
            hotspot = drawShape(g2, row, column, x1, y1, orientation);
            
            // draw the item label if there is one...
            if (isItemLabelVisible(row, column)) {
                drawItemLabelForOrientation(g2, orientation, dataset, row, column,
                                           x1, y1, meanValue.doubleValue());
            }
        }
        
        // add an item entity, if this information is being collected
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addEntity(entities, hotspot, dataset, row, column, x1, y1);
        }
    } 
    else if (pass == 0 && getItemLineVisible(row, column)) {
        drawLineToPreviousPoint(g2, statDataset, row, column, 
                               x1, y1, dataArea, domainAxis, rangeAxis, 
                               plot, orientation, dataset);
    }
}

private double calculateXCoordinate(CategoryAxis domainAxis, 
                                   Rectangle2D dataArea,
                                   CategoryPlot plot,
                                   int column,
                                   int columnCount,
                                   int visibleRow,
                                   int visibleRowCount) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column,
                columnCount,
                visibleRow, visibleRowCount,
                getItemMargin(), dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, plot.getDomainAxisEdge());
    }
}

private void drawErrorIndicators(Graphics2D g2,
                                StatisticalCategoryDataset statDataset,
                                int row, int column,
                                double meanValue,
                                double stdDevValue,
                                double x1, double y1,
                                Rectangle2D dataArea,
                                ValueAxis rangeAxis,
                                CategoryPlot plot,
                                PlotOrientation orientation) {
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double highVal = calculateHighValue(meanValue, stdDevValue, rangeAxis);
    double lowVal = calculateLowValue(meanValue, stdDevValue, rangeAxis);

    // Set paint
    if (this.errorIndicatorPaint != null) {
        g2.setPaint(this.errorIndicatorPaint);
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    
    // Set stroke
    if (this.errorIndicatorStroke != null) {
        g2.setStroke(this.errorIndicatorStroke);
    } else {
        g2.setStroke(getItemOutlineStroke(row, column));
    }
    
    drawErrorIndicatorLines(g2, x1, y1, highVal, lowVal, orientation);
}

private double calculateHighValue(double meanValue, double stdDevValue, ValueAxis rangeAxis) {
    double upperBound = rangeAxis.getRange().getUpperBound();
    if ((meanValue + stdDevValue) > upperBound) {
        return rangeAxis.valueToJava2D(upperBound, dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(meanValue + stdDevValue, dataArea, yAxisLocation);
    }
}

private double calculateLowValue(double meanValue, double stdDevValue, ValueAxis rangeAxis) {
    double lowerBound = rangeAxis.getRange().getLowerBound();
    if ((meanValue - stdDevValue) < lowerBound) {
        return rangeAxis.valueToJava2D(lowerBound, dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(meanValue - stdDevValue, dataArea, yAxisLocation);
    }
}

private void drawErrorIndicatorLines(Graphics2D g2, double x1, double y1, 
                                    double highVal, double lowVal,
                                    PlotOrientation orientation) {
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        // Main vertical line
        line.setLine(lowVal, x1, highVal, x1);
        g2.draw(line);
        // Bottom cap
        line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
        g2.draw(line);
        // Top cap
        line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
        g2.draw(line);
    } else {  // PlotOrientation.VERTICAL
        // Main vertical line
        line.setLine(x1, lowVal, x1, highVal);
        g2.draw(line);
        // Top cap
        line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
        g2.draw(line);
        // Bottom cap
        line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
        g2.draw(line);
    }
}

private Shape drawShape(Graphics2D g2, int row, int column, 
                       double x1, double y1, PlotOrientation orientation) {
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

private void drawItemLabelForOrientation(Graphics2D g2, 
                                        PlotOrientation orientation,
                                        CategoryDataset dataset,
                                        int row, int column,
                                        double x1, double y1,
                                        double meanValue) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y1, x1, (meanValue < 0.0));
    } else if (orientation == PlotOrientation.VERTICAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                x1, y1, (meanValue < 0.0));
    }
}

private void drawLineToPreviousPoint(Graphics2D g2,
                                    StatisticalCategoryDataset statDataset,
                                    int row, int column,
                                    double x1, double y1,
                                    Rectangle2D dataArea,
                                    CategoryAxis domainAxis,
                                    ValueAxis rangeAxis,
                                    CategoryPlot plot,
                                    PlotOrientation orientation,
                                    CategoryDataset dataset) {
    if (column != 0) {
        Number previousValue = statDataset.getValue(row, column - 1);
        if (previousValue != null) {
            double previous = previousValue.doubleValue();
            double x0 = calculateXCoordinate(domainAxis, dataArea, plot,
                                           column - 1, dataset.getColumnCount(),
                                           state.getVisibleSeriesIndex(row),
                                           state.getVisibleSeriesCount());
            double y0 = rangeAxis.valueToJava2D(previous, dataArea,
                    plot.getRangeAxisEdge());

            Line2D line = createLineForOrientation(orientation, x0, y0, x1, y1);
            g2.setPaint(getItemPaint(row, column));
            g2.setStroke(getItemStroke(row, column));
            g2.draw(line);
        }
    }
}

private Line2D createLineForOrientation(PlotOrientation orientation, 
                                       double x0, double y0, double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else { // PlotOrientation.VERTICAL
        return new Line2D.Double(x0, y0, x1, y1);
    }
}