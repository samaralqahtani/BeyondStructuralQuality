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

    if (!getItemVisible(row, column)) {
        return;
    }

    if (!(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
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

    double x1 = calculateXPosition(domainAxis, dataset, dataArea, plot, column, visibleRow, state.getVisibleSeriesCount());
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, plot, rangeAxis, dataArea, statDataset, row, column, meanValue, x1, y1);
        drawItemShape(g2, plot, dataset, row, column, meanValue, x1, y1);
    }

    if (pass == 0) {
        drawItemLine(g2, domainAxis, rangeAxis, dataArea, plot, statDataset, row, column, x1, y1, state.getVisibleSeriesCount());
    }

    if (pass == 1) {
        addEntity(state, dataset, row, column, x1, y1);
    }
}

private double calculateXPosition(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea, 
                                  CategoryPlot plot, int column, int visibleRow, int visibleRowCount) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    }
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawErrorIndicator(Graphics2D g2, CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, 
                                StatisticalCategoryDataset statDataset, int row, int column, Number meanValue, double x1, double y1) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }

    double valueDelta = sdv.doubleValue();
    double highVal = calculateBoundedValue(rangeAxis, dataArea, meanValue.doubleValue() + valueDelta, plot.getRangeAxisEdge());
    double lowVal = calculateBoundedValue(rangeAxis, dataArea, meanValue.doubleValue() - valueDelta, plot.getRangeAxisEdge());

    g2.setPaint(errorIndicatorPaint != null ? errorIndicatorPaint : getItemPaint(row, column));
    g2.setStroke(errorIndicatorStroke != null ? errorIndicatorStroke : getItemOutlineStroke(row, column));

    Line2D line = new Line2D.Double();
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorLines(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorLines(g2, line, x1, lowVal, highVal);
    }
}

private double calculateBoundedValue(ValueAxis rangeAxis, Rectangle2D dataArea, double value, RectangleEdge edge) {
    Range range = rangeAxis.getRange();
    if (value > range.getUpperBound()) {
        return rangeAxis.valueToJava2D(range.getUpperBound(), dataArea, edge);
    } else if (value < range.getLowerBound()) {
        return rangeAxis.valueToJava2D(range.getLowerBound(), dataArea, edge);
    }
    return rangeAxis.valueToJava2D(value, dataArea, edge);
}

private void drawHorizontalErrorLines(Graphics2D g2, Line2D line, double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0, lowVal, x1 + 5.0);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0, highVal, x1 + 5.0);
    g2.draw(line);
}

private void drawVerticalErrorLines(Graphics2D g2, Line2D line, double x1, double lowVal, double highVal) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0, highVal, x1 + 5.0, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0, lowVal, x1 + 5.0, lowVal);
    g2.draw(line);
}

private void drawItemShape(Graphics2D g2, CategoryPlot plot, CategoryDataset dataset, int row, int column, 
                           Number meanValue, double x1, double y1) {
    if (!getItemShapeVisible(row, column)) {
        return;
    }

    Shape shape = getItemShape(row, column);
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
    } else {
        shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
    }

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
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, x1, y1, meanValue.doubleValue() < 0.0);
    }
}

private void drawItemLine(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, 
                          CategoryPlot plot, StatisticalCategoryDataset statDataset, int row, int column, 
                          double x1, double y1, int visibleRowCount) {
    if (column == 0 || !getItemLineVisible(row, column)) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateXPosition(domainAxis, statDataset, dataArea, plot, column - 1, row, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = plot.getOrientation() == PlotOrientation.HORIZONTAL
            ? new Line2D.Double(y0, x0, y1, x1)
            : new Line2D.Double(x0, y0, x1, y1);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, null, dataset, row, column, x1, y1);
    }
}