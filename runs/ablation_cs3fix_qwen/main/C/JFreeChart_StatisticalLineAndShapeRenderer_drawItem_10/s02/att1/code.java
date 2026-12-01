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
            dataset.getColumnCount(), visibleRow, visibleRowCount, 
            plot.getDomainAxisEdge());
    
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicators(g2, statDataset, row, column, x1, y1, 
                meanValue, rangeAxis, dataArea, orientation, plot);
        Shape hotspot = drawShapes(g2, state, dataset, row, column, x1, y1, 
                meanValue, orientation);
        addEntityIfRequired(state, hotspot, dataset, row, column, x1, y1);
    } else if (pass == 0) {
        drawLines(g2, statDataset, row, column, x1, y1, rangeAxis, 
                domainAxis, dataArea, orientation, dataset, plot, 
                visibleRow, visibleRowCount);
    }
}

private double calculateXCoordinate(CategoryAxis domainAxis, 
        Rectangle2D dataArea, int column, int columnCount, 
        int visibleRow, int visibleRowCount, RectangleEdge edge) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, columnCount,
                visibleRow, visibleRowCount, getItemMargin(), 
                dataArea, edge);
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, edge);
    }
}

private void drawErrorIndicators(Graphics2D g2, StatisticalCategoryDataset statDataset,
        int row, int column, double x1, double y1, Number meanValue,
        ValueAxis rangeAxis, Rectangle2D dataArea, PlotOrientation orientation,
        CategoryPlot plot) {
    
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double valueDelta = sdv.doubleValue();
    
    double highVal = calculateHighValue(meanValue.doubleValue() + valueDelta,
            rangeAxis, dataArea, yAxisLocation);
    double lowVal = calculateLowValue(meanValue.doubleValue() - valueDelta,
            rangeAxis, dataArea, yAxisLocation);

    setGraphicsPropertiesForErrorIndicators(g2, row, column);
    
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorIndicators(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorIndicators(g2, line, lowVal, highVal, x1);
    }
}

private double calculateHighValue(double candidateValue, ValueAxis rangeAxis,
        Rectangle2D dataArea, RectangleEdge yAxisLocation) {
    if (candidateValue > rangeAxis.getRange().getUpperBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), 
                dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(candidateValue, dataArea, yAxisLocation);
    }
}

private double calculateLowValue(double candidateValue, ValueAxis rangeAxis,
        Rectangle2D dataArea, RectangleEdge yAxisLocation) {
    if (candidateValue < rangeAxis.getRange().getLowerBound()) {
        return rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), 
                dataArea, yAxisLocation);
    } else {
        return rangeAxis.valueToJava2D(candidateValue, dataArea, yAxisLocation);
    }
}

private void setGraphicsPropertiesForErrorIndicators(Graphics2D g2, 
        int row, int column) {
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

private void drawHorizontalErrorIndicators(Graphics2D g2, Line2D line,
        double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorIndicators(Graphics2D g2, Line2D line,
        double lowVal, double highVal, double x1) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private Shape drawShapes(Graphics2D g2, CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column, 
        double x1, double y1, Number meanValue, PlotOrientation orientation) {
    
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

private void drawLines(Graphics2D g2, StatisticalCategoryDataset statDataset,
        int row, int column, double x1, double y1, ValueAxis rangeAxis,
        CategoryAxis domainAxis, Rectangle2D dataArea, PlotOrientation orientation,
        CategoryDataset dataset, CategoryPlot plot, int visibleRow, int visibleRowCount) {
    
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    // previous data point...
    double previous = previousValue.doubleValue();
    double x0 = calculateXCoordinate(domainAxis, dataArea, column - 1,
            dataset.getColumnCount(), visibleRow, visibleRowCount,
            plot.getDomainAxisEdge());
    
    double y0 = rangeAxis.valueToJava2D(previous, dataArea,
            plot.getRangeAxisEdge());

    Line2D line = createLine(orientation, x0, y0, x1, y1);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, 
        double x0, double y0, double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else {
        return new Line2D.Double(x0, y0, x1, y1);
    }
}

private void addEntityIfRequired(CategoryItemRendererState state, Shape hotspot,
        CategoryDataset dataset, int row, int column, double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x1, y1);
    }
}