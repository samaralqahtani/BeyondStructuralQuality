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
    if (java2dValue0 == Double.NaN) {
        return;
    }

    // Y1
    double java2dValue1 = getJava2dValue(dataset.getStartValue(row, column), rangeAxis, dataArea, rangeAxisLocation);
    if (java2dValue1 == Double.NaN) {
        return;
    }

    double[] values = sortValues(java2dValue0, java2dValue1);
    java2dValue0 = values[0];
    java2dValue1 = values[1];

    Rectangle2D bar = calculateBar(plot, orientation, dataArea, domainAxis, state, row, column, java2dValue0, java2dValue1);
    if (bar == null) {
        return;
    }

    RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    drawBars(g2, plot, row, column, java2dValue0, java2dValue1, state, bar, barBase);

    drawOutline(g2, row, column, bar);

    drawItemLabel(g2, dataset, row, column, plot, bar);

    updateCrosshairValues(state, dataset, row, column, java2dValue1, domainAxis, dataArea, plot, orientation);

    collectEntityInformation(state, dataset, row, column, bar);
}

private double getJava2dValue(Number value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
    if (value == null) {
        return Double.NaN;
    }
    return rangeAxis.valueToJava2D(value.doubleValue(), dataArea, rangeAxisLocation);
}

private double[] sortValues(double value0, double value1) {
    if (value1 < value0) {
        return new double[]{value1, value0};
    }
    return new double[]{value0, value1};
}

private Rectangle2D calculateBar(CategoryPlot plot, PlotOrientation orientation, Rectangle2D dataArea, CategoryAxis domainAxis, CategoryItemRendererState state, int row, int column, double java2dValue0, double java2dValue1) {
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth, rectLength);
    }
    return null;
}

private void drawBars(Graphics2D g2, CategoryPlot plot, int row, int column, double java2dValue0, double java2dValue1, CategoryItemRendererState state, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    Number percent = dataset.getPercentComplete(row, column);
    double start = getStartPercent();
    double end = getEndPercent();
    if (percent != null) {
        double p = percent.doubleValue();
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            completeBar = new Rectangle2D.Double(java2dValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start));
            incompleteBar = new Rectangle2D.Double(java2dValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start));
        } else if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValue1 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p);
            incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValue1, rectBreadth * (end - start), rectLength * (1 - p));
        }
    }

    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private void drawOutline(Graphics2D g2, int row, int column, Rectangle2D bar) {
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

private void drawItemLabel(Graphics2D g2, GanttCategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshairValues(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, double java2dValue1, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value1.doubleValue(), datasetIndex, xx, java2dValue1, orientation);
}

private void collectEntityInformation(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}