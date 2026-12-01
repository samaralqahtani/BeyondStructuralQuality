protected void drawTasks(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         GanttCategoryDataset dataset,
                         int row,
                         int column) {

    int subIntervalCount = dataset.getSubIntervalCount(row, column);
    if (subIntervalCount == 0) {
        drawTask(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column);
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    for (int subinterval = 0; subinterval < subIntervalCount; subinterval++) {
        Number startValue = dataset.getStartValue(row, column, subinterval);
        Number endValue = dataset.getEndValue(row, column, subinterval);

        if (startValue == null || endValue == null) {
            continue;
        }

        double translatedStart = rangeAxis.valueToJava2D(startValue.doubleValue(), dataArea, rangeAxisLocation);
        double translatedEnd = rangeAxis.valueToJava2D(endValue.doubleValue(), dataArea, rangeAxisLocation);

        if (translatedEnd < translatedStart) {
            double temp = translatedEnd;
            translatedEnd = translatedStart;
            translatedStart = temp;
        }

        double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
        double rectLength = Math.abs(translatedEnd - translatedStart);
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = createBarRectangle(orientation, translatedStart, rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

        drawBarShadows(g2, bar, barBase, row, column);
        drawBar(g2, bar, barBase, row, column);

        drawCompletionBars(g2, dataset, orientation, rectStart, rectBreadth, translatedStart, rectLength, row, column, subinterval);

        if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
            drawBarOutline(g2, bar, row, column);
        }

        handleCrosshairAndEntities(state, dataset, domainAxis, dataArea, plot, row, column, subinterval, endValue, translatedEnd);
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double translatedStart, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedStart, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedStart, rectBreadth, rectLength);
    }
}

private void drawBarShadows(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, int row, int column) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, int row, int column) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void drawCompletionBars(Graphics2D g2, GanttCategoryDataset dataset, PlotOrientation orientation, double rectStart, double rectBreadth, double translatedStart, double rectLength, int row, int column, int subinterval) {
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return;
    }

    double start = getStartPercent();
    double end = getEndPercent();
    double p = percent.doubleValue();

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(translatedStart, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(translatedStart + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start));
    } else if (orientation == PlotOrientation.VERTICAL) {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedStart + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedStart, rectBreadth * (end - start), rectLength * (1 - p));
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    g2.setStroke(getItemStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
}

private void handleCrosshairAndEntities(CategoryItemRendererState state, GanttCategoryDataset dataset, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int row, int column, int subinterval, Number endValue, double translatedEnd) {
    if (subinterval == dataset.getSubIntervalCount(row, column) - 1) {
        int datasetIndex = plot.indexOf(dataset);
        Comparable columnKey = dataset.getColumnKey(column);
        Comparable rowKey = dataset.getRowKey(row);
        double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
        updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, endValue.doubleValue(), datasetIndex, xx, translatedEnd, plot.getOrientation());
    }

    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, createBarRectangle(plot.getOrientation(), translatedEnd, 0, 0, 0)); // Placeholder for bar
        }
    }
}