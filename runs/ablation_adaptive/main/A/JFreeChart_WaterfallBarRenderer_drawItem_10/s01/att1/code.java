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

    double current = calculateCurrentValue(state, dataset, row, column);
    state.setSeriesRunningTotal(current);

    int categoryCount = getColumnCount();
    PlotOrientation orientation = plot.getOrientation();

    double rectX = 0.0;
    double rectY = 0.0;

    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double[] j2dValues = calculateJ2DValues(rangeAxis, dataArea, rangeAxisLocation, current, state.getSeriesRunningTotal());
    double rectWidth = state.getBarWidth();
    double rectHeight = calculateRectHeight(j2dValues[0], j2dValues[1]);

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);

    double[] rectValues = calculateRectValues(orientation, domainAxis, categoryKey, seriesKey, dataset, dataArea, rectWidth, j2dValues[0]);
    rectX = rectValues[0];
    rectY = rectValues[1];
    rectWidth = rectValues[2];
    rectHeight = rectValues[3];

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