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
    int visibleRowCount = state.getVisibleSeriesCount();
    double categoryPosition = getCategoryPosition(
            domainAxis, dataArea, plot, dataset, column,
            visibleRow, visibleRowCount);
    double meanValue = mean.doubleValue();
    double valuePosition = rangeAxis.valueToJava2D(
            meanValue, dataArea, plot.getRangeAxisEdge());

    Shape hotspot = null;

    if (pass == 1) {
        drawErrorIndicator(g2, dataArea, plot, rangeAxis,
                statisticalDataset, row, column, categoryPosition,
                meanValue, orientation);

        hotspot = drawItemShape(g2, dataset, row, column,
                categoryPosition, valuePosition, meanValue, orientation);
    } else if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, dataArea, plot, domainAxis, rangeAxis,
                dataset, statisticalDataset, row, column,
                visibleRow, visibleRowCount, categoryPosition,
                valuePosition, orientation);
    }

    if (pass == 1) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addEntity(entities, hotspot, dataset, row, column,
                    categoryPosition, valuePosition);
        }
    }
}

private double getCategoryPosition(CategoryAxis domainAxis,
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
                                double categoryPosition,
                                double meanValue,
                                PlotOrientation orientation) {
    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    double delta = standardDeviation.doubleValue();
    double lowerBound = rangeAxis.getRange().getLowerBound();
    double upperBound = rangeAxis.getRange().getUpperBound();
    double lowValue = Math.max(meanValue - delta, lowerBound);
    double highValue = Math.min(meanValue + delta, upperBound);

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double lowPosition = rangeAxis.valueToJava2D(
            lowValue, dataArea, rangeAxisEdge);
    double highPosition = rangeAxis.valueToJava2D(
            highValue, dataArea, rangeAxisEdge);

    g2.setPaint(errorIndicatorPaint != null
            ? errorIndicatorPaint
            : getItemPaint(row, column));
    g2.setStroke(errorIndicatorStroke != null
            ? errorIndicatorStroke
            : getItemOutlineStroke(row, column));

    drawErrorBars(g2, orientation, categoryPosition,
            lowPosition, highPosition);
}

private void drawErrorBars(Graphics2D g2,
                           PlotOrientation orientation,
                           double categoryPosition,
                           double lowPosition,
                           double highPosition) {
    final double capWidth = 5.0;
    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(lowPosition, categoryPosition,
                highPosition, categoryPosition);
        g2.draw(line);

        line.setLine(lowPosition, categoryPosition - capWidth,
                lowPosition, categoryPosition + capWidth);
        g2.draw(line);

        line.setLine(highPosition, categoryPosition - capWidth,
                highPosition, categoryPosition + capWidth);
        g2.draw(line);
        return;
    }

    line.setLine(categoryPosition, lowPosition,
            categoryPosition, highPosition);
    g2.draw(line);

    line.setLine(categoryPosition - capWidth, highPosition,
            categoryPosition + capWidth, highPosition);
    g2.draw(line);

    line.setLine(categoryPosition - capWidth, lowPosition,
            categoryPosition + capWidth, lowPosition);
    g2.draw(line);
}

private Shape drawItemShape(Graphics2D g2,
                            CategoryDataset dataset,
                            int row,
                            int column,
                            double categoryPosition,
                            double valuePosition,
                            double meanValue,
                            PlotOrientation orientation) {
    if (!getItemShapeVisible(row, column)) {
        return null;
    }

    Shape shape = createTranslatedItemShape(
            row, column, categoryPosition, valuePosition, orientation);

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
        drawStatisticalItemLabel(g2, dataset, row, column,
                categoryPosition, valuePosition, meanValue, orientation);
    }

    return shape;
}

private Shape createTranslatedItemShape(int row,
                                        int column,
                                        double categoryPosition,
                                        double valuePosition,
                                        PlotOrientation orientation) {
    Shape shape = getItemShape(row, column);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(
                shape, valuePosition, categoryPosition);
    }

    return ShapeUtilities.createTranslatedShape(
            shape, categoryPosition, valuePosition);
}

private void drawStatisticalItemLabel(Graphics2D g2,
                                      CategoryDataset dataset,
                                      int row,
                                      int column,
                                      double categoryPosition,
                                      double valuePosition,
                                      double meanValue,
                                      PlotOrientation orientation) {
    boolean negative = meanValue < 0.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                valuePosition, categoryPosition, negative);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column,
                categoryPosition, valuePosition, negative);
    }
}

private void drawConnectingLine(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                CategoryDataset dataset,
                                StatisticalCategoryDataset statisticalDataset,
                                int row,
                                int column,
                                int visibleRow,
                                int visibleRowCount,
                                double categoryPosition,
                                double valuePosition,
                                PlotOrientation orientation) {
    if (column == 0) {
        return;
    }

    Number previousValue = statisticalDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousCategoryPosition = getCategoryPosition(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double previousValuePosition = rangeAxis.valueToJava2D(
            previousValue.doubleValue(),
            dataArea,
            plot.getRangeAxisEdge());

    Line2D line;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(
                previousValuePosition,
                previousCategoryPosition,
                valuePosition,
                categoryPosition);
    } else {
        line = new Line2D.Double(
                previousCategoryPosition,
                previousValuePosition,
                categoryPosition,
                valuePosition);
    }

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}