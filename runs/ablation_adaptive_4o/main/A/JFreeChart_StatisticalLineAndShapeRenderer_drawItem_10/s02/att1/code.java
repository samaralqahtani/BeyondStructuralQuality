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

    if (!getItemVisible(row, column)) return;

    if (!(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) return;

    StatisticalCategoryDataset statDataset = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) return;

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateXPosition(domainAxis, dataset, column, visibleRow, state.getVisibleSeriesCount(), dataArea, plot);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawStandardDeviationLines(g2, statDataset, rangeAxis, dataArea, plot, row, column, meanValue, x1, orientation);
        Shape hotspot = drawItemShape(g2, dataset, row, column, orientation, x1, y1);
        drawItemLabel(g2, dataset, row, column, orientation, x1, y1, meanValue.doubleValue());
        addEntity(state, dataset, row, column, x1, y1, hotspot);
    }

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, statDataset, domainAxis, rangeAxis, dataArea, plot, row, column, x1, y1, orientation);
    }
}

private double calculateXPosition(CategoryAxis domainAxis, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount, Rectangle2D dataArea, CategoryPlot plot) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    }
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawStandardDeviationLines(Graphics2D g2, StatisticalCategoryDataset statDataset, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, int row, int column, Number meanValue, double x1, PlotOrientation orientation) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) return;

    double valueDelta = sdv.doubleValue();
    double highVal = calculateBoundedValue(rangeAxis, meanValue.doubleValue() + valueDelta, dataArea, plot.getRangeAxisEdge());
    double lowVal = calculateBoundedValue(rangeAxis, meanValue.doubleValue() - valueDelta, dataArea, plot.getRangeAxisEdge());

    g2.setPaint(this.errorIndicatorPaint != null ? this.errorIndicatorPaint : getItemPaint(row, column));
    g2.setStroke(this.errorIndicatorStroke != null ? this.errorIndicatorStroke : getItemOutlineStroke(row, column));

    drawErrorLines(g2, orientation, x1, highVal, lowVal);
}

private double calculateBoundedValue(ValueAxis rangeAxis, double value, Rectangle2D dataArea, RectangleEdge edge) {
    double bound = value > rangeAxis.getRange().getUpperBound() ? rangeAxis.getRange().getUpperBound() :
                   value < rangeAxis.getRange().getLowerBound() ? rangeAxis.getRange().getLowerBound() : value;
    return rangeAxis.valueToJava2D(bound, dataArea, edge);
}

private void drawErrorLines(Graphics2D g2, PlotOrientation orientation, double x1, double highVal, double lowVal) {
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(lowVal, x1, highVal, x1);
        g2.draw(line);
        drawHorizontalCaps(g2, lowVal, highVal, x1);
    } else {
        line.setLine(x1, lowVal, x1, highVal);
        g2.draw(line);
        drawVerticalCaps(g2, x1, highVal, lowVal);
    }
}

private void drawHorizontalCaps(Graphics2D g2, double lowVal, double highVal, double x1) {
    g2.draw(new Line2D.Double(lowVal, x1 - 5.0, lowVal, x1 + 5.0));
    g2.draw(new Line2D.Double(highVal, x1 - 5.0, highVal, x1 + 5.0));
}

private void drawVerticalCaps(Graphics2D g2, double x1, double highVal, double lowVal) {
    g2.draw(new Line2D.Double(x1 - 5.0, highVal, x1 + 5.0, highVal));
    g2.draw(new Line2D.Double(x1 - 5.0, lowVal, x1 + 5.0, lowVal));
}

private Shape drawItemShape(Graphics2D g2, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1) {
    if (!getItemShapeVisible(row, column)) return null;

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

    return shape;
}

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1, double meanValue) {
    if (!isItemLabelVisible(row, column)) return;

    boolean negative = meanValue < 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column, y1, x1, negative);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, negative);
    }
}

private void drawConnectingLine(Graphics2D g2, StatisticalCategoryDataset statDataset, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, int row, int column, double x1, double y1, PlotOrientation orientation) {
    if (column == 0) return;

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) return;

    double x0 = calculateXPosition(domainAxis, statDataset, column - 1, state.getVisibleSeriesIndex(row), state.getVisibleSeriesCount(), dataArea, plot);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y0, x0, y1, x1) : new Line2D.Double(x0, y0, x1, y1);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double x1, double y1, Shape hotspot) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x1, y1);
    }
}