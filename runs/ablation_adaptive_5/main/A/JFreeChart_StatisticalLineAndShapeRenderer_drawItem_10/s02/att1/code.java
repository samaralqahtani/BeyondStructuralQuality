@Override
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

    StatisticalCategoryDataset statisticalDataset =
            (StatisticalCategoryDataset) dataset;
    Number mean = statisticalDataset.getMeanValue(row, column);
    if (mean == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double meanValue = mean.doubleValue();
    double x = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column, visibleRow,
            state.getVisibleSeriesCount());
    double y = rangeAxis.valueToJava2D(
            meanValue, dataArea, plot.getRangeAxisEdge());

    Shape hotspot = null;

    if (pass == 1) {
        drawErrorIndicator(
                g2, dataArea, plot, rangeAxis, statisticalDataset,
                row, column, meanValue, x, orientation);

        hotspot = drawItemShape(
                g2, dataset, row, column, meanValue, x, y, orientation);
    }

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(
                g2, dataArea, plot, domainAxis, rangeAxis,
                statisticalDataset, row, column, visibleRow,
                state.getVisibleSeriesCount(), x, y, orientation);
    }

    if (pass == 1) {
        addItemEntity(state, hotspot, dataset, row, column, x, y);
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

    double deviation = standardDeviation.doubleValue();
    double lowerBound = rangeAxis.getRange().getLowerBound();
    double upperBound = rangeAxis.getRange().getUpperBound();
    double lowValue = Math.max(mean - deviation, lowerBound);
    double highValue = Math.min(mean + deviation, upperBound);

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
    final double capWidth = 5.0d;

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(low, categoryPosition, high, categoryPosition));
        g2.draw(new Line2D.Double(
                low, categoryPosition - capWidth,
                low, categoryPosition + capWidth));
        g2.draw(new Line2D.Double(
                high, categoryPosition - capWidth,
                high, categoryPosition + capWidth));
        return;
    }

    g2.draw(new Line2D.Double(categoryPosition, low, categoryPosition, high));
    g2.draw(new Line2D.Double(
            categoryPosition - capWidth, high,
            categoryPosition + capWidth, high));
    g2.draw(new Line2D.Double(
            categoryPosition - capWidth, low,
            categoryPosition + capWidth, low));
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
        drawLabel(g2, dataset, row, column, mean, x, y, orientation);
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

private void drawLabel(Graphics2D g2,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       double mean,
                       double x,
                       double y,
                       PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(
                g2, orientation, dataset, row, column, y, x, mean < 0.0);
        return;
    }

    drawItemLabel(
            g2, orientation, dataset, row, column, x, y, mean < 0.0);
}

private void drawConnectingLine(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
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

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double previousY = rangeAxis.valueToJava2D(
            previousValue.doubleValue(),
            dataArea,
            plot.getRangeAxisEdge());

    Line2D line = orientation == PlotOrientation.HORIZONTAL
            ? new Line2D.Double(previousY, previousX, y, x)
            : new Line2D.Double(previousX, previousY, x, y);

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