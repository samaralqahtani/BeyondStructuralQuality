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

    double current = calculateCurrent(state, dataset, row, column);
    state.setSeriesRunningTotal(current);

    int categoryCount = getColumnCount();
    PlotOrientation orientation = plot.getOrientation();

    double rectX = 0.0;
    double rectY = 0.0;

    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double[] j2dValues = calculateJ2DValues(rangeAxis, dataArea, rangeAxisLocation, state.getSeriesRunningTotal(), current);
    double rectWidth = state.getBarWidth();
    double rectHeight = calculateRectHeight(j2dValues);

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);

    if (orientation == PlotOrientation.HORIZONTAL) {
        calculateHorizontalRectValues(domainAxis, categoryKey, seriesKey, dataset, dataArea, j2dValues, rectWidth, rectHeight);
    } else if (orientation == PlotOrientation.VERTICAL) {
        calculateVerticalRectValues(domainAxis, categoryKey, seriesKey, dataset, dataArea, j2dValues, rectWidth);
    }

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    Paint seriesPaint = calculateSeriesPaint(column, categoryCount, current - state.getSeriesRunningTotal());

    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        seriesPaint = getGradientPaintTransformer().transform(gp, bar);
    }

    g2.setPaint(seriesPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, bar);
    drawItemLabel(g2, dataset, row, column, plot, bar, current - state.getSeriesRunningTotal());
    addItemEntity(state, dataset, row, column, bar);
}