protected void drawTasks(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         GanttCategoryDataset dataset,
                         int row,
                         int column) {

    int count = dataset.getSubIntervalCount(row, column);
    if (count == 0) {
        drawTask(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column);
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    for (int subinterval = 0; subinterval < count; subinterval++) {
        drawSubInterval(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, subinterval, orientation, rangeAxisLocation);
    }
}

private void drawSubInterval(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             GanttCategoryDataset dataset,
                             int row,
                             int column,
                             int subinterval,
                             PlotOrientation orientation,
                             RectangleEdge rangeAxisLocation) {

    double[] translatedValues = getTranslatedValues(dataset, row, column, subinterval, dataArea, rangeAxis, rangeAxisLocation);
    if (translatedValues == null) {
        return;
    }

    double rectStart = calculateBarW0(plot, plot.getOrientation(),
            dataArea, domainAxis, state, row, column);
    double rectLength = Math.abs(translatedValues[1] - translatedValues[0]);
    double rectBreadth = state.getBarWidth();

    Rectangle2D bar = getBar(plot, translatedValues[0], rectStart, rectLength, rectBreadth);
    RectangleEdge barBase = getBarBase(plot);

    Rectangle2D[] taskBars = getTaskBars(dataset, row, column, subinterval, orientation, translatedValues[0], rectStart, rectLength, rectBreadth);

    drawBars(g2, row, column, bar, barBase, taskBars, state);

    if (subinterval == dataset.getSubIntervalCount(row, column) - 1) {
        updateCrosshairValues(state, plot, domainAxis, dataset, row, column, translatedValues[1], dataArea);
    }

    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}

private void drawBars(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, Rectangle2D[] taskBars, CategoryItemRendererState state) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    if (taskBars[0] != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(taskBars[0]);
    }
    if (taskBars[1] != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(taskBars[1]);
    }
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}