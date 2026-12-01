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

    double[] translatedValues = getTranslatedValues(dataset, row, column, subinterval, dataArea, rangeAxisLocation, rangeAxis);
    if (translatedValues == null) {
        return;
    }

    double rectStart = calculateBarW0(plot, plot.getOrientation(),
            dataArea, domainAxis, state, row, column);
    double rectLength = Math.abs(translatedValues[1] - translatedValues[0]);
    double rectBreadth = state.getBarWidth();

    Rectangle2D bar = getBar(orientation, translatedValues[0], rectStart, rectLength, rectBreadth);
    RectangleEdge barBase = getBarBase(orientation);

    Rectangle2D[] taskBars = getTaskBars(orientation, translatedValues[0], rectStart, rectLength, rectBreadth, dataset, row, column, subinterval);

    drawBars(g2, row, column, bar, barBase, taskBars);

    if (subinterval == dataset.getSubIntervalCount(row, column) - 1) {
        updateCrosshairValues(state, plot, domainAxis, dataArea, dataset, row, column, translatedValues[1]);
    }

    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}

private double[] getTranslatedValues(GanttCategoryDataset dataset, int row, int column, int subinterval, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, ValueAxis rangeAxis) {
    Number value0 = dataset.getStartValue(row, column, subinterval);
    Number value1 = dataset.getEndValue(row, column, subinterval);
    if (value0 == null || value1 == null) {
        return null;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double translatedValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    if (translatedValue1 < translatedValue0) {
        return new double[]{translatedValue1, translatedValue0};
    } else {
        return new double[]{translatedValue0, translatedValue1};
    }
}

private Rectangle2D getBar(PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, rectLength);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    } else {
        return RectangleEdge.BOTTOM;
    }
}

private Rectangle2D[] getTaskBars(PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth, GanttCategoryDataset dataset, int row, int column, int subinterval) {
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    double start = getStartPercent();
    double end = getEndPercent();
    if (percent != null) {
        double p = percent.doubleValue();
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(translatedValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start)),
                    new Rectangle2D.Double(translatedValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start))
            };
        } else {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                    new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0, rectBreadth * (end - start), rectLength * (1 - p))
            };
        }
    }
    return new Rectangle2D[0];
}

private void drawBars(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, Rectangle2D[] taskBars) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    for (Rectangle2D taskBar : taskBars) {
        if (taskBar != null) {
            g2.setPaint(taskBar == taskBars[0] ? getCompletePaint() : getIncompletePaint());
            g2.fill(taskBar);
        }
    }

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void updateCrosshairValues(CategoryItemRendererState state, CategoryPlot plot, CategoryAxis domainAxis, Rectangle2D dataArea, GanttCategoryDataset dataset, int row, int column, double translatedValue1) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), dataset.getEndValue(row, column, dataset.getSubIntervalCount(row, column) - 1).doubleValue(), datasetIndex, xx, translatedValue1, plot.getOrientation());
}