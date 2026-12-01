protected void drawTask(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        CategoryAxis domainAxis,
                        ValueAxis rangeAxis,
                        GanttCategoryDataset dataset,
                        int row,
                        int column) {

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    // Y0
    double java2dValue0 = getJava2dValue(dataset.getEndValue(row, column), rangeAxis, dataArea, rangeAxisLocation);
    if (java2dValue0 == -1) {
        return;
    }

    // Y1
    double java2dValue1 = getJava2dValue(dataset.getStartValue(row, column), rangeAxis, dataArea, rangeAxisLocation);
    if (java2dValue1 == -1) {
        return;
    }

    double[] values = sortValues(java2dValue0, java2dValue1);
    java2dValue0 = values[0];
    java2dValue1 = values[1];

    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    Rectangle2D bar = createBar(orientation, java2dValue0, rectStart, rectLength, rectBreadth);
    RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    Number percent = dataset.getPercentComplete(row, column);
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    if (percent != null) {
        double p = percent.doubleValue();
        Rectangle2D[] bars = createCompleteIncompleteBars(plot.getOrientation(), java2dValue0, rectStart, rectLength, rectBreadth, start, end, p);
        completeBar = bars[0];
        incompleteBar = bars[1];
    }

    paintBars(g2, row, column, bar, barBase, completeBar, incompleteBar);

    drawOutline(g2, row, column, bar);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }

    updateCrosshair(state, plot, domainAxis, dataset, row, column, java2dValue1, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}