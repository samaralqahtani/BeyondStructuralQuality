protected void drawTask(Graphics2D g2,
                            CategoryItemRendererState state,
                            Rectangle2D dataArea,
                            CategoryPlot plot,
                            CategoryAxis domainAxis,
                            ValueAxis rangeAxis,
                            GanttCategoryDataset dataset,
                            int row,
                            int column) {

        double java2dValue0 = getJava2dValue(dataset.getEndValue(row, column), rangeAxis, dataArea, plot.getRangeAxisEdge());
        double java2dValue1 = getJava2dValue(dataset.getStartValue(row, column), rangeAxis, dataArea, plot.getRangeAxisEdge());

        if (java2dValue1 < java2dValue0) {
            double temp = java2dValue1;
            java2dValue1 = java2dValue0;
            java2dValue0 = temp;
        }

        double rectStart = calculateBarW0(plot, plot.getOrientation(), dataArea, domainAxis, state, row, column);
        double rectBreadth = state.getBarWidth();
        double rectLength = Math.abs(java2dValue1 - java2dValue0);

        Rectangle2D bar = createRectangle2D(plot.getOrientation(), java2dValue0, rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = plot.getOrientation() == PlotOrientation.HORIZONTAL ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

        double start = getStartPercent();
        double end = getEndPercent();
        Number percent = dataset.getPercentComplete(row, column);

        Rectangle2D completeBar = null;
        Rectangle2D incompleteBar = null;

        if (percent != null) {
            double p = percent.doubleValue();
            completeBar = createCompleteBar(plot.getOrientation(), java2dValue0, rectStart, rectLength, rectBreadth, p, start, end);
            incompleteBar = createIncompleteBar(plot.getOrientation(), java2dValue0, rectStart, rectLength, rectBreadth, p, start, end);
        }

        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
        }
        getBarPainter().paintBar(g2, this, row, column, bar, barBase);

        paintCompleteIncompleteBars(g2, completeBar, incompleteBar);

        drawBarOutline(g2, row, column, bar);

        CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
        if (generator != null && isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
        }

        updateCrosshairValues(state, dataset, row, column, java2dValue1, domainAxis, dataArea, plot);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }

    private double getJava2dValue(Number value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
        if (value == null) {
            return 0;
        }
        return rangeAxis.valueToJava2D(value.doubleValue(), dataArea, rangeAxisLocation);
    }

    private Rectangle2D createRectangle2D(PlotOrientation orientation, double java2dValue0, double rectStart, double rectLength, double rectBreadth) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
        } else {
            return new Rectangle2D.Double(rectStart, java2dValue0, rectBreadth, rectLength);
        }
    }

    private void paintCompleteIncompleteBars(Graphics2D g2, Rectangle2D completeBar, Rectangle2D incompleteBar) {
        if (completeBar != null) {
            g2.setPaint(getCompletePaint());
            g2.fill(completeBar);
        }
        if (incompleteBar != null) {
            g2.setPaint(getIncompletePaint());
            g2.fill(incompleteBar);
        }
    }

    private void drawBarOutline(Graphics2D g2, int row, int column, Rectangle2D bar) {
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

    private void updateCrosshairValues(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, double java2dValue1, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot) {
        int datasetIndex = plot.indexOf(dataset);
        Comparable columnKey = dataset.getColumnKey(column);
        Comparable rowKey = dataset.getRowKey(row);
        double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
        updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), java2dValue1, datasetIndex, xx, java2dValue1, plot.getOrientation());
    }