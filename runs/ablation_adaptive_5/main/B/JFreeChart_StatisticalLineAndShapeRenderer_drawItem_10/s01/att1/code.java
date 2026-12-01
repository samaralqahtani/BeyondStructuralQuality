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

    StatisticalCategoryDataset statDataset
            = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    int visibleRowCount = state.getVisibleSeriesCount();
    PlotOrientation orientation = plot.getOrientation();
    double mean = meanValue.doubleValue();
    double x1 = calculateCategoryPosition(domainAxis, dataset, dataArea,
            plot, column, visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(mean, dataArea,
            plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, dataArea, plot, rangeAxis, statDataset,
                row, column, orientation, x1, mean);

        Shape hotspot = drawItemShape(g2, dataset, row, column,
                orientation, x1, y1, mean);
        addItemEntity(state, hotspot, dataset, row, column, x1, y1);
    }
    else if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, dataArea, plot, domainAxis, rangeAxis,
                dataset, statDataset, row, column, orientation, visibleRow,
                visibleRowCount, x1, y1);
    }
}

private double calculateCategoryPosition(CategoryAxis domainAxis,
                                         CategoryDataset dataset,
                                         Rectangle2D dataArea,
                                         CategoryPlot plot,
                                         int column,
                                         int visibleRow,
                                         int visibleRowCount) {

    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(
                column, dataset.getColumnCount(), visibleRow,
                visibleRowCount, getItemMargin(), dataArea,
                plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());
}

private void drawErrorIndicator(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                PlotOrientation orientation,
                                double categoryPosition,
                                double mean) {

    Number deviationValue = dataset.getStdDevValue(row, column);
    if (deviationValue == null) {
        return;
    }

    double deviation = deviationValue.doubleValue();
    double upperValue = Math.min(mean + deviation,
            rangeAxis.getRange().getUpperBound());
    double lowerValue = Math.max(mean - deviation,
            rangeAxis.getRange().getLowerBound());
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double high = rangeAxis.valueToJava2D(
            upperValue, dataArea, rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(
            lowerValue, dataArea, rangeAxisEdge);

    setErrorIndicatorStyle(g2, row, column);
    drawErrorIndicatorLines(g2, orientation, categoryPosition, low, high);
}

private void setErrorIndicatorStyle(Graphics2D g2,
                                    int row,
                                    int column) {

    Paint paint = this.errorIndicatorPaint;
    if (paint == null) {
        paint = getItemPaint(row, column);
    }
    g2.setPaint(paint);

    Stroke stroke = this.errorIndicatorStroke;
    if (stroke == null) {
        stroke = getItemOutlineStroke(row, column);
    }
    g2.setStroke(stroke);
}

private void drawErrorIndicatorLines(Graphics2D g2,
                                     PlotOrientation orientation,
                                     double categoryPosition,
                                     double low,
                                     double high) {

    double capSize = 5.0d;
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
    }
    else {
        line.setLine(categoryPosition, low, categoryPosition, high);
        g2.draw(line);
        line.setLine(categoryPosition - capSize, high,
                categoryPosition + capSize, high);
        g2.draw(line);
        line.setLine(categoryPosition - capSize, low,
                categoryPosition + capSize, low);
        g2.draw(line);
    }
}

private Shape drawItemShape(Graphics2D g2,
                            CategoryDataset dataset,
                            int row,
                            int column,
                            PlotOrientation orientation,
                            double x,
                            double y,
                            double value) {

    if (!getItemShapeVisible(row, column)) {
        return null;
    }

    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    else {
        shape = ShapeUtilities.createTranslatedShape(shape, x, y);
    }

    fillItemShape(g2, shape, row, column);
    drawItemShapeOutline(g2, shape, row, column);
    drawItemValueLabel(g2, dataset, row, column, orientation,
            x, y, value);

    return shape;
}

private void fillItemShape(Graphics2D g2,
                           Shape shape,
                           int row,
                           int column) {

    if (!getItemShapeFilled(row, column)) {
        return;
    }

    if (getUseFillPaint()) {
        g2.setPaint(getItemFillPaint(row, column));
    }
    else {
        g2.setPaint(getItemPaint(row, column));
    }
    g2.fill(shape);
}

private void drawItemShapeOutline(Graphics2D g2,
                                  Shape shape,
                                  int row,
                                  int column) {

    if (!getDrawOutlines()) {
        return;
    }

    if (getUseOutlinePaint()) {
        g2.setPaint(getItemOutlinePaint(row, column));
    }
    else {
        g2.setPaint(getItemPaint(row, column));
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.draw(shape);
}

private void drawItemValueLabel(Graphics2D g2,
                                CategoryDataset dataset,
                                int row,
                                int column,
                                PlotOrientation orientation,
                                double x,
                                double y,
                                double value) {

    if (!isItemLabelVisible(row, column)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, value < 0.0);
    }
    else {
        drawItemLabel(g2, orientation, dataset, row, column,
                x, y, value < 0.0);
    }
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
                                PlotOrientation orientation,
                                int visibleRow,
                                int visibleRowCount,
                                double x1,
                                double y1) {

    if (column == 0) {
        return;
    }

    Number previousValue = statDataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateCategoryPosition(domainAxis, dataset, dataArea,
            plot, column - 1, visibleRow, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(),
            dataArea, plot.getRangeAxisEdge());

    Line2D line;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(y0, x0, y1, x1);
    }
    else {
        line = new Line2D.Double(x0, y0, x1, y1);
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