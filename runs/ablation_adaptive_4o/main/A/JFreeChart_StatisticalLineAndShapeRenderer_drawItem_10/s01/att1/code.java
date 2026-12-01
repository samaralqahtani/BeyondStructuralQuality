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

    if (!isItemVisible(dataset, row, column)) {
        return;
    }

    StatisticalCategoryDataset statDataset = getStatisticalDataset(dataset);
    if (statDataset == null) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
        return;
    }

    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double x1 = calculateXCoordinate(domainAxis, dataset, dataArea, plot, state, row, column);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, plot, rangeAxis, dataArea, statDataset, meanValue, row, column, x1);
        drawItemShape(g2, plot, dataset, row, column, x1, y1, meanValue);
    }

    if (pass == 0) {
        drawItemLine(g2, domainAxis, rangeAxis, dataArea, plot, statDataset, state, row, column, x1, y1);
    }

    if (pass == 1) {
        addEntityToCollection(state, dataset, row, column, x1, y1);
    }
}

private boolean isItemVisible(CategoryDataset dataset, int row, int column) {
    return getItemVisible(row, column) && dataset instanceof StatisticalCategoryDataset;
}

private StatisticalCategoryDataset getStatisticalDataset(CategoryDataset dataset) {
    return dataset instanceof StatisticalCategoryDataset ? (StatisticalCategoryDataset) dataset : null;
}

private double calculateXCoordinate(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea,
                                    CategoryPlot plot, CategoryItemRendererState state, int row, int column) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();

    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount,
                getItemMargin(), dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private void drawErrorIndicator(Graphics2D g2, CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea,
                                 StatisticalCategoryDataset statDataset, Number meanValue, int row, int column, double x1) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv == null) {
        return;
    }

    double valueDelta = sdv.doubleValue();
    double highVal = calculateBoundedValue(rangeAxis, dataArea, meanValue.doubleValue() + valueDelta, true);
    double lowVal = calculateBoundedValue(rangeAxis, dataArea, meanValue.doubleValue() - valueDelta, false);

    g2.setPaint(getErrorIndicatorPaint(row, column));
    g2.setStroke(getErrorIndicatorStroke(row, column));

    Line2D line = new Line2D.Double();
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalErrorLines(g2, line, lowVal, highVal, x1);
    } else {
        drawVerticalErrorLines(g2, line, x1, lowVal, highVal);
    }
}

private double calculateBoundedValue(ValueAxis rangeAxis, Rectangle2D dataArea, double value, boolean isUpperBound) {
    double bound = isUpperBound ? rangeAxis.getRange().getUpperBound() : rangeAxis.getRange().getLowerBound();
    return rangeAxis.valueToJava2D(Math.min(Math.max(value, rangeAxis.getRange().getLowerBound()), bound), dataArea,
            rangeAxis.getRangeAxisEdge());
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

private void drawItemShape(Graphics2D g2, CategoryPlot plot, CategoryDataset dataset, int row, int column,
                           double x1, double y1, Number meanValue) {
    if (!getItemShapeVisible(row, column)) {
        return;
    }

    Shape shape = getItemShape(row, column);
    PlotOrientation orientation = plot.getOrientation();
    shape = orientation == PlotOrientation.HORIZONTAL
            ? ShapeUtilities.createTranslatedShape(shape, y1, x1)
            : ShapeUtilities.createTranslatedShape(shape, x1, y1);

    if (getItemShapeFilled(row, column)) {
        g2.setPaint(getItemFillPaint(row, column));
        g2.fill(shape);
    }

    if (getDrawOutlines()) {
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, meanValue.doubleValue() < 0.0);
    }
}

private void drawItemLine(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
                          CategoryPlot plot, StatisticalCategoryDataset statDataset, CategoryItemRendererState state,
                          int row, int column, double x1, double y1) {
    if (column == 0 || !getItemLineVisible(row, column)) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateXCoordinate(domainAxis, statDataset, dataArea, plot, state, row, column - 1);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = plot.getOrientation() == PlotOrientation.HORIZONTAL
            ? new Line2D.Double(y0, x0, y1, x1)
            : new Line2D.Double(x0, y0, x1, y1);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void addEntityToCollection(CategoryItemRendererState state, CategoryDataset dataset, int row, int column,
                                   double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, null, dataset, row, column, x1, y1);
    }
}

private Paint getErrorIndicatorPaint(int row, int column) {
    return this.errorIndicatorPaint != null ? this.errorIndicatorPaint : getItemPaint(row, column);
}

private Stroke getErrorIndicatorStroke(int row, int column) {
    return this.errorIndicatorStroke != null ? this.errorIndicatorStroke : getItemOutlineStroke(row, column);
}