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
    PlotOrientation orientation = plot.getOrientation();
    double mean = meanValue.doubleValue();
    double x1 = calculateItemPosition(
            domainAxis, dataArea, plot, dataset, column,
            visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(
            mean, dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, dataArea, plot, rangeAxis,
                statisticalDataset, row, column, mean, x1, orientation);

        Shape hotspot = drawItemShape(g2, dataset, row, column,
                mean, x1, y1, orientation);
        addItemEntity(state, hotspot, dataset, row, column, x1, y1);
    }
    else if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, dataArea, plot, domainAxis, rangeAxis,
                statisticalDataset, row, column, visibleRow,
                visibleRowCount, x1, y1, orientation);
    }
}

private double calculateItemPosition(CategoryAxis domainAxis,
                                     Rectangle2D dataArea,
                                     CategoryPlot plot,
                                     CategoryDataset dataset,
                                     int column,
                                     int visibleRow,
                                     int visibleRowCount) {

    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(
                column, dataset.getColumnCount(), visibleRow,
                visibleRowCount, getItemMargin(), dataArea,
                plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawErrorIndicator(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                double mean,
                                double x,
                                PlotOrientation orientation) {

    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double delta = standardDeviation.doubleValue();
    double upperBound = rangeAxis.getRange().getUpperBound();
    double lowerBound = rangeAxis.getRange().getLowerBound();

    double highValue;
    if (mean + delta > upperBound) {
        highValue = rangeAxis.valueToJava2D(
                upperBound, dataArea, rangeAxisEdge);
    }
    else {
        highValue = rangeAxis.valueToJava2D(
                mean + delta, dataArea, rangeAxisEdge);
    }

    double lowValue;
    if (mean + delta < lowerBound) {
        lowValue = rangeAxis.valueToJava2D(
                lowerBound, dataArea, rangeAxisEdge);
    }
    else {
        lowValue = rangeAxis.valueToJava2D(
                mean - delta, dataArea, rangeAxisEdge);
    }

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

    drawErrorIndicatorLines(
            g2, orientation, x, lowValue, highValue);
}

private void drawErrorIndicatorLines(Graphics2D g2,
                                     PlotOrientation orientation,
                                     double itemPosition,
                                     double lowValue,
                                     double highValue) {

    double capLength = 5.0d;
    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(lowValue, itemPosition, highValue, itemPosition);
        g2.draw(line);
        line.setLine(lowValue, itemPosition - capLength,
                lowValue, itemPosition + capLength);
        g2.draw(line);
        line.setLine(highValue, itemPosition - capLength,
                highValue, itemPosition + capLength);
        g2.draw(line);
    }
    else {
        line.setLine(itemPosition, lowValue, itemPosition, highValue);
        g2.draw(line);
        line.setLine(itemPosition - capLength, highValue,
                itemPosition + capLength, highValue);
        g2.draw(line);
        line.setLine(itemPosition - capLength, lowValue,
                itemPosition + capLength, lowValue);
        g2.draw(line);
    }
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

    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    else {
        shape = ShapeUtilities.createTranslatedShape(shape, x, y);
    }

    fillItemShape(g2, shape, row, column);
    drawItemShapeOutline(g2, shape, row, column);
    drawStatisticalItemLabel(
            g2, orientation, dataset, row, column, mean, x, y);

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

private void drawStatisticalItemLabel(Graphics2D g2,
                                      PlotOrientation orientation,
                                      CategoryDataset dataset,
                                      int row,
                                      int column,
                                      double mean,
                                      double x,
                                      double y) {

    if (!isItemLabelVisible(row, column)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, mean < 0.0);
    }
    else {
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

    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateItemPosition(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(
            previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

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