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

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    int visibleRowCount = state.getVisibleSeriesCount();

    StatisticalCategoryDataset statDataset = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateX1(domainAxis, dataset, column, visibleRow, visibleRowCount, dataArea, plot);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, plot, rangeAxis, dataArea, statDataset, row, column, meanValue, orientation, x1);
        drawShape(g2, dataset, row, column, orientation, x1, y1, meanValue);
    }

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, domainAxis, rangeAxis, dataset, statDataset, row, column, visibleRow, visibleRowCount, dataArea, plot, orientation, x1, y1);
    }

    if (pass == 1) {
        addEntity(state, dataset, row, column, x1, y1);
    }
}

private double calculateX1(CategoryAxis domainAxis, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount, Rectangle2D dataArea, CategoryPlot plot) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private void drawErrorIndicator(Graphics2D g2, CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, StatisticalCategoryDataset statDataset, int row, int column, Number meanValue, PlotOrientation orientation, double x1) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double valueDelta = sdv.doubleValue();
    double highVal = calculateBound(rangeAxis, dataArea, yAxisLocation, meanValue.doubleValue() + valueDelta, true);
    double lowVal = calculateBound(rangeAxis, dataArea, yAxisLocation, meanValue.doubleValue() - valueDelta, false);

    g2.setPaint(this.errorIndicatorPaint != null ? this.errorIndicatorPaint : getItemPaint(row, column));
    g2.setStroke(this.errorIndicatorStroke != null ? this.errorIndicatorStroke : getItemOutlineStroke(row, column));

    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorIndicator(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorIndicator(g2, line, x1, lowVal, highVal);
    }
}

private double calculateBound(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge yAxisLocation, double value, boolean isUpper) {
    double bound = isUpper ? rangeAxis.getRange().getUpperBound() : rangeAxis.getRange().getLowerBound();
    return rangeAxis.valueToJava2D(Math.min(Math.max(value, rangeAxis.getRange().getLowerBound()), bound), dataArea, yAxisLocation);
}

private void drawHorizontalErrorIndicator(Graphics2D g2, Line2D line, double lowVal, double highVal, double x1) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalErrorIndicator(Graphics2D g2, Line2D line, double x1, double lowVal, double highVal) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private void drawShape(Graphics2D g2, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1, Number meanValue) {
    if (!getItemShapeVisible(row, column)) {
        return;
    }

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
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, meanValue.doubleValue() < 0.0);
    }
}

private void drawLine(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, CategoryDataset dataset, StatisticalCategoryDataset statDataset, int row, int column, int visibleRow, int visibleRowCount, Rectangle2D dataArea, CategoryPlot plot, PlotOrientation orientation, double x1, double y1) {
    if (column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateX1(domainAxis, dataset, column - 1, visibleRow, visibleRowCount, dataArea, plot);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y0, x0, y1, x1) : new Line2D.Double(x0, y0, x1, y1);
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