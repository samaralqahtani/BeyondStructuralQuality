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

    if (!isItemVisible(row, column, dataset)) {
        return;
    }

    if (dataset instanceof StatisticalCategoryDataset) {
        drawStatisticalItem(g2, state, dataArea, plot, domainAxis, rangeAxis, (StatisticalCategoryDataset) dataset, row, column, pass);
    } else {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
    }
}

private boolean isItemVisible(int row, int column, CategoryDataset dataset) {
    return getItemVisible(row, column) && dataset != null;
}

private void drawStatisticalItem(Graphics2D g2,
                                 CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 StatisticalCategoryDataset statDataset,
                                 int row,
                                 int column,
                                 int pass) {

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    int visibleRowCount = state.getVisibleSeriesCount();

    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateX1(domainAxis, dataArea, plot, statDataset, row, column, visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    drawStandardDeviationLines(g2, plot, rangeAxis, statDataset, row, column, pass, orientation, x1, y1, dataArea);
    drawItemShape(g2, row, column, pass, orientation, x1, y1, meanValue);
    drawItemLine(g2, plot, domainAxis, rangeAxis, statDataset, row, column, pass, orientation, x1, y1, dataArea, visibleRow, visibleRowCount);
    addItemEntity(state, statDataset, row, column, x1, y1);
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, StatisticalCategoryDataset statDataset, int row, int column, int visibleRow, int visibleRowCount) {
    return getUseSeriesOffset() ?
            domainAxis.getCategorySeriesMiddle(column, statDataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge()) :
            domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawStandardDeviationLines(Graphics2D g2, CategoryPlot plot, ValueAxis rangeAxis, StatisticalCategoryDataset statDataset, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea) {
    if (pass == 1 && statDataset.getStdDevValue(row, column) != null) {
        double highVal = calculateHighVal(rangeAxis, statDataset, row, column, dataArea, plot.getRangeAxisEdge());
        double lowVal = calculateLowVal(rangeAxis, statDataset, row, column, dataArea, plot.getRangeAxisEdge());

        setPaintAndStroke(g2, row, column);
        drawLines(g2, orientation, x1, highVal, lowVal);
    }
}

private double calculateHighVal(ValueAxis rangeAxis, StatisticalCategoryDataset statDataset, int row, int column, Rectangle2D dataArea, RectangleEdge yAxisLocation) {
    double valueDelta = statDataset.getStdDevValue(row, column).doubleValue();
    double adjustedValue = statDataset.getMeanValue(row, column).doubleValue() + valueDelta;
    return adjustedValue > rangeAxis.getRange().getUpperBound() ?
            rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), dataArea, yAxisLocation) :
            rangeAxis.valueToJava2D(adjustedValue, dataArea, yAxisLocation);
}

private double calculateLowVal(ValueAxis rangeAxis, StatisticalCategoryDataset statDataset, int row, int column, Rectangle2D dataArea, RectangleEdge yAxisLocation) {
    double valueDelta = statDataset.getStdDevValue(row, column).doubleValue();
    double adjustedValue = statDataset.getMeanValue(row, column).doubleValue() - valueDelta;
    return adjustedValue < rangeAxis.getRange().getLowerBound() ?
            rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), dataArea, yAxisLocation) :
            rangeAxis.valueToJava2D(adjustedValue, dataArea, yAxisLocation);
}

private void setPaintAndStroke(Graphics2D g2, int row, int column) {
    g2.setPaint(this.errorIndicatorPaint != null ? this.errorIndicatorPaint : getItemPaint(row, column));
    g2.setStroke(this.errorIndicatorStroke != null ? this.errorIndicatorStroke : getItemOutlineStroke(row, column));
}

private void drawLines(Graphics2D g2, PlotOrientation orientation, double x1, double highVal, double lowVal) {
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalLines(g2, line, x1, highVal, lowVal);
    } else {
        drawVerticalLines(g2, line, x1, highVal, lowVal);
    }
}

private void drawHorizontalLines(Graphics2D g2, Line2D line, double x1, double highVal, double lowVal) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalLines(Graphics2D g2, Line2D line, double x1, double highVal, double lowVal) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private void drawItemShape(Graphics2D g2, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, Number meanValue) {
    if (pass == 1 && getItemShapeVisible(row, column)) {
        Shape shape = getItemShape(row, column);
        shape = orientation == PlotOrientation.HORIZONTAL ? ShapeUtilities.createTranslatedShape(shape, y1, x1) : ShapeUtilities.createTranslatedShape(shape, x1, y1);

        if (getItemShapeFilled(row, column)) {
            g2.setPaint(getUseFillPaint() ? getItemFillPaint(row, column) : getItemPaint(row, column));
            g2.fill(shape);
        }

        if (getDrawOutlines()) {
            g2.setPaint(getUseOutlinePaint() ? getItemOutlinePaint(row, column) : getItemPaint(row, column));
            g2.setStroke(getItemOutlineStroke(row, column));
            g2.draw(shape);
        }

        if (isItemLabelVisible(row, column)) {
            drawItemLabel(g2, orientation, row, column, x1, y1, meanValue);
        }
    }
}

private void drawItemLabel(Graphics2D g2, PlotOrientation orientation, int row, int column, double x1, double y1, Number meanValue) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, row, column, y1, x1, meanValue.doubleValue() < 0.0);
    } else {
        drawItemLabel(g2, orientation, row, column, x1, y1, meanValue.doubleValue() < 0.0);
    }
}

private void drawItemLine(Graphics2D g2, CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis, StatisticalCategoryDataset statDataset, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea, int visibleRow, int visibleRowCount) {
    if (pass == 0 && getItemLineVisible(row, column) && column != 0) {
        Number previousValue = statDataset.getValue(row, column - 1);
        if (previousValue != null) {
            double x0 = calculateX0(domainAxis, dataArea, plot, statDataset, row, column, visibleRow, visibleRowCount);
            double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

            Line2D line = orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y0, x0, y1, x1) : new Line2D.Double(x0, y0, x1, y1);
            g2.setPaint(getItemPaint(row, column));
            g2.setStroke(getItemStroke(row, column));
            g2.draw(line);
        }
    }
}

private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, StatisticalCategoryDataset statDataset, int row, int column, int visibleRow, int visibleRowCount) {
    return getUseSeriesOffset() ?
            domainAxis.getCategorySeriesMiddle(column - 1, statDataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge()) :
            domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void addItemEntity(CategoryItemRendererState state, StatisticalCategoryDataset statDataset, int row, int column, double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, null, statDataset, row, column, x1, y1);
    }
}