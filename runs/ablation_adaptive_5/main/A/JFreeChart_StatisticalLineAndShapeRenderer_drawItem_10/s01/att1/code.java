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

    int visibleRowCount = state.getVisibleSeriesCount();
    double mean = meanValue.doubleValue();
    double x1 = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column,
            visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(
            mean, dataArea, plot.getRangeAxisEdge());
    PlotOrientation orientation = plot.getOrientation();

    if (pass == 0) {
        drawConnectingLine(g2, dataArea, plot, domainAxis, rangeAxis,
                statDataset, row, column, visibleRow, visibleRowCount,
                x1, y1, orientation);
        return;
    }

    if (pass != 1) {
        return;
    }

    drawErrorIndicator(g2, dataArea, plot, rangeAxis, statDataset,
            row, column, mean, x1, orientation);

    Shape hotspot = drawItemShape(g2, dataset, row, column, mean,
            x1, y1, orientation);

    addItemEntity(state, hotspot, dataset, row, column, x1, y1);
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
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double low = rangeAxis.valueToJava2D(
            lowValue, dataArea, rangeAxisEdge);
    double high = rangeAxis.valueToJava2D(
            highValue, dataArea, rangeAxisEdge);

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

    Shape shape = translateItemShape(
            getItemShape(row, column), orientation, x, y);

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

    drawItemLabelIfVisible(
            g2, dataset, row, column, mean, x, y, orientation);
    return shape;
}

private Shape translateItemShape(Shape shape,
                                 PlotOrientation orientation,
                                 double x,
                                 double y) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    return ShapeUtilities.createTranslatedShape(shape, x, y);
}

private void drawItemLabelIfVisible(Graphics2D g2,
                                    CategoryDataset dataset,
                                    int row,
                                    int column,
                                    double mean,
                                    double x,
                                    double y,
                                    PlotOrientation orientation) {
    if (!isItemLabelVisible(row, column)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, mean < 0.0);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column,
                x, y, mean < 0.0);
    }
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
                                double x1,
                                double y1,
                                PlotOrientation orientation) {
    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(
            previousValue.doubleValue(),
            dataArea,
            plot.getRangeAxisEdge());

    Line2D line = createConnectingLine(orientation, x0, y0, x1, y1);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createConnectingLine(PlotOrientation orientation,
                                    double x0,
                                    double y0,
                                    double x1,
                                    double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    return new Line2D.Double(x0, y0, x1, y1);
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