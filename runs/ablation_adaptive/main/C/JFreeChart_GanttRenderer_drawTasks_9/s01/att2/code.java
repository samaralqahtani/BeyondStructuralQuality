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
            double[] translatedValues = getTranslatedValues(dataset, dataArea, rangeAxis, rangeAxisLocation, row, column, subinterval);
            if (translatedValues == null) {
                continue;
            }

            double rectStart = calculateBarW0(plot, plot.getOrientation(),
                    dataArea, domainAxis, state, row, column);
            double rectLength = Math.abs(translatedValues[1] - translatedValues[0]);
            double rectBreadth = state.getBarWidth();

            Rectangle2D bar = createBar(plot, translatedValues[0], translatedValues[1], rectStart, rectBreadth);
            RectangleEdge barBase = plot.getOrientation() == PlotOrientation.HORIZONTAL ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

            Rectangle2D[] taskBars = createTaskBars(dataset, orientation, translatedValues[0], translatedValues[1], rectStart, rectBreadth, row, column, subinterval);
            paintBars(g2, row, column, bar, barBase, taskBars);

            if (subinterval == count - 1) {
                updateCrosshair(state, plot, dataset, domainAxis, dataArea, row, column, translatedValues[1]);
            }

            if (state.getInfo() != null) {
                EntityCollection entities = state.getEntityCollection();
                if (entities != null) {
                    addItemEntity(entities, dataset, row, column, bar);
                }
            }
        }
    }

    private double[] getTranslatedValues(GanttCategoryDataset dataset, Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge rangeAxisLocation, int row, int column, int subinterval) {
        Number value0 = dataset.getStartValue(row, column, subinterval);
        Number value1 = dataset.getEndValue(row, column, subinterval);
        if (value0 == null || value1 == null) {
            return null;
        }

        double translatedValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
        double translatedValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

        if (translatedValue1 < translatedValue0) {
            return new double[]{translatedValue1, translatedValue0};
        }
        return new double[]{translatedValue0, translatedValue1};
    }

    private Rectangle2D createBar(CategoryPlot plot, double translatedValue0, double translatedValue1, double rectStart, double rectBreadth) {
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(translatedValue0, rectStart, translatedValue1 - translatedValue0, rectBreadth);
        } else {
            return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, translatedValue1 - translatedValue0);
        }
    }

    private Rectangle2D[] createTaskBars(GanttCategoryDataset dataset, PlotOrientation orientation, double translatedValue0, double translatedValue1, double rectStart, double rectBreadth, int row, int column, int subinterval) {
        Number percent = dataset.getPercentComplete(row, column, subinterval);
        if (percent == null) {
            return new Rectangle2D[]{null, null};
        }

        double start = getStartPercent();
        double end = getEndPercent();
        double p = percent.doubleValue();
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(translatedValue0, rectStart + start * rectBreadth, (translatedValue1 - translatedValue0) * p, rectBreadth * (end - start)),
                    new Rectangle2D.Double(translatedValue0 + (translatedValue1 - translatedValue0) * p, rectStart + start * rectBreadth, (translatedValue1 - translatedValue0) * (1 - p), rectBreadth * (end - start))
            };
        } else {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue1 - (translatedValue1 - translatedValue0) * p, rectBreadth * (end - start), (translatedValue1 - translatedValue0) * p),
                    new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0, rectBreadth * (end - start), (translatedValue1 - translatedValue0) * (1 - p))
            };
        }
    }

    private void paintBars(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, Rectangle2D[] taskBars) {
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

    private void updateCrosshair(CategoryItemRendererState state, CategoryPlot plot, GanttCategoryDataset dataset, CategoryAxis domainAxis, Rectangle2D dataArea, int row, int column, double translatedValue1) {
        int datasetIndex = plot.indexOf(dataset);
        Comparable columnKey = dataset.getColumnKey(column);
        Comparable rowKey = dataset.getRowKey(row);
        double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
        updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), dataset.getEndValue(row, column, dataset.getSubIntervalCount(row, column) - 1).doubleValue(), datasetIndex, xx, translatedValue1, plot.getOrientation());
    }