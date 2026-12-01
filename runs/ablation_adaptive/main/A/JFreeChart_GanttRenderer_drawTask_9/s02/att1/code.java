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
    Number value0 = dataset.getEndValue(row, column);
    Number value1 = dataset.getStartValue(row, column);
    if (value0 == null || value1 == null) {
        return;
    }

    double[] java2dValues = calculateJava2DValues(rangeAxis, dataArea, rangeAxisLocation, value0, value1);
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValues[1] - java2dValues[0]);

    Rectangle2D bar = calculateBar(orientation, java2dValues, rectStart, rectLength, rectBreadth);
    RectangleEdge barBase = calculateBarBase(orientation);

    Number percent = dataset.getPercentComplete(row, column);
    double start = getStartPercent();
    double end = getEndPercent();
    Rectangle2D[] bars = calculateCompleteIncompleteBars(percent, plot, java2dValues, rectStart, rectLength, rectBreadth, start, end);

    paintBars(g2, row, column, bar, barBase, bars);

    drawOutlineIfNecessary(g2, row, column, bar, state);

    generateItemLabelIfNecessary(g2, dataset, row, column, plot, bar);

    updateCrosshairValues(state, dataset, row, column, value1, domainAxis, dataArea, plot, java2dValues);

    collectEntityAndToolTipInformation(state, dataset, row, column, bar);
}

private double[] calculateJava2DValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, Number value0, Number value1) {
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temp;
    }

    return new double[]{java2dValue0, java2dValue1};
}

private Rectangle2D calculateBar(PlotOrientation orientation, double[] java2dValues, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValues[0], rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValues[1], rectBreadth, rectLength);
    }
}

private RectangleEdge calculateBarBase(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;
}

private Rectangle2D[] calculateCompleteIncompleteBars(Number percent, CategoryPlot plot, double[] java2dValues, double rectStart, double rectLength, double rectBreadth, double start, double end) {
    if (percent == null) {
        return new Rectangle2D[]{null, null};
    }

    double p = percent.doubleValue();
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D[]{
                new Rectangle2D.Double(java2dValues[0], rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start)),
                new Rectangle2D.Double(java2dValues[0] + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start))
        };
    } else {
        return new Rectangle2D[]{
                new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValues[1] + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValues[1], rectBreadth * (end - start), rectLength * (1 - p))
        };
    }
}

private void paintBars(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, Rectangle2D[] bars) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    if (bars[0] != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(bars[0]);
    }
    if (bars[1] != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(bars[1]);
    }
}

private void drawOutlineIfNecessary(Graphics2D g2, int row, int column, Rectangle2D bar, CategoryItemRendererState state) {
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void generateItemLabelIfNecessary(Graphics2D g2, GanttCategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshairValues(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Number value1, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, double[] java2dValues) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value1.doubleValue(), datasetIndex, xx, java2dValues[1], plot.getOrientation());
}

private void collectEntityAndToolTipInformation(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}