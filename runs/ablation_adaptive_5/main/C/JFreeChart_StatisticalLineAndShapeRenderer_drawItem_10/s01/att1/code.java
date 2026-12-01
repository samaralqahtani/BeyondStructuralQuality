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

    if (pass == 1 && dataset instanceof StatisticalCategoryDataset) {
        drawErrorIndicator(g2, state, dataArea, plot, domainAxis, rangeAxis,
                (StatisticalCategoryDataset) dataset, row, column);
    }

    super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis,
            dataset, row, column, pass);
}

private void drawErrorIndicator(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column) {

    if (!getItemVisible(row, column)) {
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    Number meanValue = dataset.getMeanValue(row, column);
    Number deviationValue = dataset.getStdDevValue(row, column);
    if (meanValue == null || deviationValue == null) {
        return;
    }

    double itemPosition = calculateItemPosition(
            state, dataArea, plot, domainAxis, dataset, visibleRow, column);

    double mean = meanValue.doubleValue();
    double deviation = deviationValue.doubleValue();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Range range = rangeAxis.getRange();

    double highValue = Math.min(mean + deviation, range.getUpperBound());
    double lowValue = Math.max(mean - deviation, range.getLowerBound());

    double high = rangeAxis.valueToJava2D(
            highValue, dataArea, rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(
            lowValue, dataArea, rangeAxisEdge);

    setErrorIndicatorStyle(g2, row, column);
    drawErrorIndicatorLines(
            g2, plot.getOrientation(), itemPosition, low, high);
}

private double calculateItemPosition(CategoryItemRendererState state,
                                     Rectangle2D dataArea,
                                     CategoryPlot plot,
                                     CategoryAxis domainAxis,
                                     CategoryDataset dataset,
                                     int visibleRow,
                                     int column) {

    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(
                column,
                dataset.getColumnCount(),
                visibleRow,
                state.getVisibleSeriesCount(),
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
                                     double itemPosition,
                                     double low,
                                     double high) {

    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(low, itemPosition, high, itemPosition);
        g2.draw(line);
        line.setLine(low, itemPosition - 5.0d, low, itemPosition + 5.0d);
        g2.draw(line);
        line.setLine(high, itemPosition - 5.0d, high, itemPosition + 5.0d);
        g2.draw(line);
    }
    else {
        line.setLine(itemPosition, low, itemPosition, high);
        g2.draw(line);
        line.setLine(itemPosition - 5.0d, high,
                itemPosition + 5.0d, high);
        g2.draw(line);
        line.setLine(itemPosition - 5.0d, low,
                itemPosition + 5.0d, low);
        g2.draw(line);
    }
}