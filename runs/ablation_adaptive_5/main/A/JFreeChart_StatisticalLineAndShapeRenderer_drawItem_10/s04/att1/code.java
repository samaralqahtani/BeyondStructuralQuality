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
    Number meanValue = statisticalDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    int visibleRowCount = state.getVisibleSeriesCount();
    double mean = meanValue.doubleValue();
    double x = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column,
            visibleRow, visibleRowCount);
    double y = rangeAxis.valueToJava2D(
            mean, dataArea, plot.getRangeAxisEdge());
    PlotOrientation orientation = plot.getOrientation();

    if (pass == 1) {
        drawErrorIndicator(g2, statisticalDataset, rangeAxis, dataArea,
                plot, orientation, row, column, mean, x);
    }

    Shape hotspot = null;
    if (pass == 1 && getItemShapeVisible(row, column)) {
        hotspot = drawItemShape(g2, dataset, orientation, row, column,
                mean, x, y);
    }

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, statisticalDataset, domainAxis, rangeAxis,
                dataArea, plot, dataset, orientation, row, column,
                visibleRow, visibleRowCount, x, y);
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
                                StatisticalCategoryDataset dataset,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                PlotOrientation orientation,
                                int row,
                                int column,
                                double mean,
                                double categoryPosition) {
    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    double delta = standardDeviation.doubleValue();
    double upperValue = Math.min(
            mean + delta, rangeAxis.getRange().getUpperBound());
    double lowerValue = Math.max(
            mean - delta, rangeAxis.getRange().getLowerBound());

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double high = rangeAxis.valueToJava2D(
            upperValue, dataArea, rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(
            lowerValue, dataArea, rangeAxisEdge);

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
    final double capSize = 5.0;
    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawLine(g2, line, low, categoryPosition, high, categoryPosition);
        drawLine(g2, line, low, categoryPosition - capSize,
                low, categoryPosition + capSize);
        drawLine(g2, line, high, categoryPosition - capSize,
                high, categoryPosition + capSize);
        return;
    }

    drawLine(g2, line, categoryPosition, low, categoryPosition, high);
    drawLine(g2, line, categoryPosition - capSize, high,
            categoryPosition + capSize, high);
    drawLine(g2, line, categoryPosition - capSize, low,
            categoryPosition + capSize, low);
}

private void drawLine(Graphics2D g2,
                      Line2D line,
                      double x1,
                      double y1,
                      double x2,
                      double y2) {
    line.setLine(x1, y1, x2, y2);
    g2.draw(line);
}

private Shape drawItemShape(Graphics2D g2,
                            CategoryDataset dataset,
                            PlotOrientation orientation,
                            int row,
                            int column,
                            double mean,
                            double x,
                            double y) {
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

    if (isItemLabelVisible(row, column)) {
        drawItemLabelForOrientation(
                g2, dataset, orientation, row, column, mean, x, y);
    }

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

private void drawItemLabelForOrientation(Graphics2D g2,
                                         CategoryDataset dataset,
                                         PlotOrientation orientation,
                                         int row,
                                         int column,
                                         double mean,
                                         double x,
                                         double y) {
    boolean negative = mean < 0.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, negative);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column,
                x, y, negative);
    }
}

private void drawConnectingLine(Graphics2D g2,
                                StatisticalCategoryDataset dataset,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryDataset categoryDataset,
                                PlotOrientation orientation,
                                int row,
                                int column,
                                int visibleRow,
                                int visibleRowCount,
                                double x,
                                double y) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateCategoryPosition(
            domainAxis, dataArea, plot, categoryDataset, column - 1,
            visibleRow, visibleRowCount);
    double previousY = rangeAxis.valueToJava2D(
            previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = createConnectingLine(
            orientation, previousX, previousY, x, y);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createConnectingLine(PlotOrientation orientation,
                                    double previousX,
                                    double previousY,
                                    double x,
                                    double y) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(previousY, previousX, y, x);
    }
    return new Line2D.Double(previousX, previousY, x, y);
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