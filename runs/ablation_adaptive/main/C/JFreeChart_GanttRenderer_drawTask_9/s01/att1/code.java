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

        double[] values = correctValues(java2dValue0, java2dValue1);
        java2dValue0 = values[0];
        java2dValue1 = values[1];

        Rectangle2D bar = calculateBar(orientation, java2dValue0, java2dValue1, calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column), state.getBarWidth());

        Rectangle2D[] taskBars = calculateTaskBars(orientation, java2dValue0, java2dValue1, state.getBarWidth(), dataset.getPercentComplete(row, column), getStartPercent(), getEndPercent());

        drawBars(g2, bar, taskBars, row, column, isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD, getItemOutlineStroke(row, column), getItemOutlinePaint(row, column));

        CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
        if (generator != null && isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
        }

        updateCrosshairValues(state, dataset, row, column, java2dValue1, domainAxis, dataArea, plot.getDomainAxisEdge(), orientation);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }

    private double getJava2dValue(Number value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
        if (value == null) {
            return Double.NaN;
        }
        return rangeAxis.valueToJava2D(value.doubleValue(), dataArea, rangeAxisLocation);
    }

    private double[] correctValues(double value0, double value1) {
        if (value1 < value0) {
            return new double[]{value1, value0};
        }
        return new double[]{value0, value1};
    }

    private Rectangle2D calculateBar(PlotOrientation orientation, double value0, double value1, double rectStart, double rectBreadth) {
        double rectLength = Math.abs(value1 - value0);
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(value0, rectStart, rectLength, rectBreadth);
        } else {
            return new Rectangle2D.Double(rectStart, value1, rectBreadth, rectLength);
        }
    }

    private Rectangle2D[] calculateTaskBars(PlotOrientation orientation, double value0, double value1, double rectBreadth, Number percent, double start, double end) {
        if (percent == null) {
            return new Rectangle2D[]{null, null};
        }
        double p = percent.doubleValue();
        double rectLength = Math.abs(value1 - value0);
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(value0, rectBreadth * start, rectLength * p, rectBreadth * (end - start)),
                    new Rectangle2D.Double(value0 + rectLength * p, rectBreadth * start, rectLength * (1 - p), rectBreadth * (end - start))
            };
        } else {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(rectBreadth * start, value1 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                    new Rectangle2D.Double(rectBreadth * start, value1, rectBreadth * (end - start), rectLength * (1 - p))
            };
        }
    }

    private void drawBars(Graphics2D g2, Rectangle2D bar, Rectangle2D[] taskBars, int row, int column, boolean drawOutline, Stroke stroke, Paint paint) {
        if (getShadowsVisible()) {
            getBarPainter().paintBarShadow(g2, this, row, column, bar, RectangleEdge.BOTTOM, true);
        }
        getBarPainter().paintBar(g2, this, row, column, bar, RectangleEdge.BOTTOM);

        if (taskBars[0] != null) {
            g2.setPaint(getCompletePaint());
            g2.fill(taskBars[0]);
        }
        if (taskBars[1] != null) {
            g2.setPaint(getIncompletePaint());
            g2.fill(taskBars[1]);
        }

        if (drawOutline && stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }

    private void updateCrosshairValues(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, double value1, CategoryAxis domainAxis, Rectangle2D dataArea, RectangleEdge domainAxisEdge, PlotOrientation orientation) {
        int datasetIndex = state.getPlot().indexOf(dataset);
        Comparable columnKey = dataset.getColumnKey(column);
        Comparable rowKey = dataset.getRowKey(row);
        double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, domainAxisEdge);
        updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value1, datasetIndex, xx, value1, orientation);
    }