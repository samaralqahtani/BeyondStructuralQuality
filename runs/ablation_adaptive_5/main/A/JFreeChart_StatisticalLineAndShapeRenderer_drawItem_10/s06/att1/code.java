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

    StatisticalCategoryDataset statisticalDataset
            = (StatisticalCategoryDataset) dataset;
    Number meanValue = statisticalDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    int visibleRowCount = state.getVisibleSeriesCount();
    double mean = meanValue.doubleValue();
    double x1 = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column,
            visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(
            mean, dataArea, plot.getRangeAxisEdge());
    PlotOrientation orientation = plot.getOrientation();

    if (pass == 1) {
        drawErrorIndicator(g2, statisticalDataset, rangeAxis, dataArea,
                plot, row, column, mean, x1, orientation);
    }

    Shape hotspot = null;
    if (pass == 1 && getItemShapeVisible(row, column)) {
        hotspot = drawStatisticalItemShape(g2, dataset, row, column,
                mean, x1, y1, orientation);
    }

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, statisticalDataset, domainAxis, rangeAxis,
                dataArea, plot, dataset, row, column, visibleRow,
                visibleRowCount, x1, y1, orientation);
    }

    if (pass == 1) {
        addItemEntity(state, hotspot, dataset, row, column, x1, y1);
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
                                StatisticalCategoryDataset dataset,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                int row,
                                int column,
                                double mean,
                                double x,
                                PlotOrientation orientation) {
    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    double delta = standardDeviation.doubleValue();
    double upperBound = rangeAxis.getRange().getUpperBound();
    double lowerBound = rangeAxis.getRange().getLowerBound();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double highValue = Math.min(mean + delta, upperBound);
    double lowValue = Math.max(mean - delta, lowerBound);
    double high = rangeAxis.valueToJava2D(
            highValue, dataArea, rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(
            lowValue, dataArea, rangeAxisEdge);

    g2.setPaint(errorIndicatorPaint != null
            ? errorIndicatorPaint
            : getItemPaint(row, column));
    g2.setStroke(errorIndicatorStroke != null
            ? errorIndicatorStroke
            : getItemOutlineStroke(row, column));

    drawErrorBars(g2, orientation, x, low, high);
}

private void drawErrorBars(Graphics2D g2,
                           PlotOrientation orientation,
                           double categoryPosition,
                           double low,
                           double high) {
    final double capSize = 5.0;
    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(low, categoryPosition, high, categoryPosition);
        g2.draw(line);
        line.setLine(low, categoryPosition - capSize,
                low, categoryPosition + capSize);
        g2.draw(line);
        line.setLine(high, categoryPosition - capSize,
                high, categoryPosition + capSize);
        g2.draw(line);
        return;
    }

    line.setLine(categoryPosition, low, categoryPosition, high);
    g2.draw(line);
    line.setLine(categoryPosition - capSize, high,
            categoryPosition + capSize, high);
    g2.draw(line);
    line.setLine(categoryPosition - capSize, low,
            categoryPosition + capSize, low);
    g2.draw(line);
}

private Shape drawStatisticalItemShape(Graphics2D g2,
                                       CategoryDataset dataset,
                                       int row,
                                       int column,
                                       double mean,
                                       double x,
                                       double y,
                                       PlotOrientation orientation) {
    Shape shape = getItemShape(row, column);
    double shapeX = orientation == PlotOrientation.HORIZONTAL ? y : x;
    double shapeY = orientation == PlotOrientation.HORIZONTAL ? x : y;
    shape = ShapeUtilities.createTranslatedShape(shape, shapeX, shapeY);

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
                shapeX, shapeY, mean < 0.0);
    }

    return shape;
}

private void drawConnectingLine(Graphics2D g2,
                                StatisticalCategoryDataset dataset,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryDataset categoryDataset,
                                int row,
                                int column,
                                int visibleRow,
                                int visibleRowCount,
                                double x1,
                                double y1,
                                PlotOrientation orientation) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateCategoryPosition(
            domainAxis, dataArea, plot, categoryDataset, column - 1,
            visibleRow, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(
            previousValue.doubleValue(),
            dataArea,
            plot.getRangeAxisEdge());

    Line2D line = orientation == PlotOrientation.HORIZONTAL
            ? new Line2D.Double(y0, x0, y1, x1)
            : new Line2D.Double(x0, y0, x1, y1);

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