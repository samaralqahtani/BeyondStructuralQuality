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
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column, pass);
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    StatisticalCategoryDataset statDataset =
            (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    int visibleRowCount = state.getVisibleSeriesCount();
    double mean = meanValue.doubleValue();
    double x = calculateCategoryPosition(domainAxis, dataArea, plot, dataset,
            column, visibleRow, visibleRowCount);
    double y = rangeAxis.valueToJava2D(
            mean, dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, dataArea, plot, rangeAxis, statDataset,
                row, column, mean, x, orientation);

        Shape hotspot = drawItemShape(g2, dataset, row, column, mean,
                x, y, orientation);
        addItemEntity(state, hotspot, dataset, row, column, x, y);
    } else if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, dataArea, plot, domainAxis, rangeAxis,
                dataset, statDataset, row, column, visibleRow,
                visibleRowCount, x, y, orientation);
    }
}

private double calculateCategoryPosition(CategoryAxis domainAxis,
                                         Rectangle2D dataArea,
                                         CategoryPlot plot,
                                         CategoryDataset dataset,
                                         int column,
                                         int visibleRow,
                                         int visibleRowCount) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(
                column,
                dataset.getColumnCount(),
                visibleRow,
                visibleRowCount,
                getItemMargin(),
                dataArea,
                plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(
            column,
            getColumnCount(),
            dataArea,
            plot.getDomainAxisEdge());
}

private void drawErrorIndicator(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                double mean,
                                double categoryPosition,
                                PlotOrientation orientation) {
    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    double delta = standardDeviation.doubleValue();
    double lowerBound = rangeAxis.getRange().getLowerBound();
    double upperBound = rangeAxis.getRange().getUpperBound();
    double lowValue = Math.max(mean - delta, lowerBound);
    double highValue = Math.min(mean + delta, upperBound);

    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double low = rangeAxis.valueToJava2D(lowValue, dataArea, axisEdge);
    double high = rangeAxis.valueToJava2D(highValue, dataArea, axisEdge);

    g2.setPaint(errorIndicatorPaint != null
            ? errorIndicatorPaint
            : getItemPaint(row, column));
    g2.setStroke(errorIndicatorStroke != null
            ? errorIndicatorStroke
            : getItemOutlineStroke(row, column));

    drawErrorBars(g2, orientation, categoryPosition, low, high);
}

private void drawErrorBars(Graphics2D g2,
                           PlotOrientation orientation,
                           double categoryPosition,
                           double low,
                           double high) {
    final double capWidth = 5.0;
    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(low, categoryPosition, high, categoryPosition);
        g2.draw(line);
        line.setLine(low, categoryPosition - capWidth,
                low, categoryPosition + capWidth);
        g2.draw(line);
        line.setLine(high, categoryPosition - capWidth,
                high, categoryPosition + capWidth);
        g2.draw(line);
        return;
    }

    line.setLine(categoryPosition, low, categoryPosition, high);
    g2.draw(line);
    line.setLine(categoryPosition - capWidth, high,
            categoryPosition + capWidth, high);
    g2.draw(line);
    line.setLine(categoryPosition - capWidth, low,
            categoryPosition + capWidth, low);
    g2.draw(line);
}

private Shape drawItemShape(Graphics2D g2,
                            CategoryDataset dataset,
                            int row,
                            int column,
                            double mean,
                            double x,
                            double y,
                            PlotOrientation orientation) {
    if (!getItemShapeVisible(row, column)) {
        return null;
    }

    Shape shape = createTranslatedItemShape(
            getItemShape(row, column), x, y, orientation);

    if (getItemShapeFilled(row, column)) {
        g2.setPaint(getUseFillPaint()
                ? getItemFillPaint(row, column)
                : getItemPaint(row, column));
        g2.fill(shape);
    }

    if (getDrawOutlines()) {
        g2.setPaint(getUseOutlinePaint()
                ? getItemOutlinePaint(row, column)
                : getItemPaint(row, column));
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column,
                orientation == PlotOrientation.HORIZONTAL ? y : x,
                orientation == PlotOrientation.HORIZONTAL ? x : y,
                mean < 0.0);
    }

    return shape;
}

private Shape createTranslatedItemShape(Shape shape,
                                        double x,
                                        double y,
                                        PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    return ShapeUtilities.createTranslatedShape(shape, x, y);
}

private void drawConnectingLine(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                CategoryDataset dataset,
                                StatisticalCategoryDataset statDataset,
                                int row,
                                int column,
                                int visibleRow,
                                int visibleRowCount,
                                double x,
                                double y,
                                PlotOrientation orientation) {
    if (column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double previousY = rangeAxis.valueToJava2D(
            previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(previousY, previousX, y, x);
    } else {
        line = new Line2D.Double(previousX, previousY, x, y);
    }

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void addItemEntity(CategoryItemRendererState state,
                           Shape hotspot,
                           CategoryDataset dataset,
                           int row,
                           int column,
                           double x,
                           double y) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x, y);
    }
}