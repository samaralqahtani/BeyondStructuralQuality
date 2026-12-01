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

        drawBars(g2, row, column, bar, barBase, taskBars);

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

    private double[] getTranslatedValues(GanttCategoryDataset dataset, int row, int column, int subinterval, Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge rangeAxisLocation) {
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

    private Rectangle2D getBar(CategoryPlot plot, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D.Double(translatedValue0, rectStart, rectLength, rectBreadth);
        } else {
            return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, rectLength);
        }
    }

    private RectangleEdge getBarBase(CategoryPlot plot) {
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            return RectangleEdge.LEFT;
        } else {
            return RectangleEdge.BOTTOM;
        }
    }

    private Rectangle2D[] getTaskBars(GanttCategoryDataset dataset, int row, int column, int subinterval, PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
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
        } else {
            return new Rectangle2D[]{null, null};
        }
    }

    private void drawBars(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, Rectangle2D[] taskBars) {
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

    private void updateCrosshairValues(CategoryItemRendererState state, CategoryPlot plot, CategoryAxis domainAxis, GanttCategoryDataset dataset, int row, int column, double translatedValue1, Rectangle2D dataArea) {
        int datasetIndex = plot.indexOf(dataset);
        Comparable columnKey = dataset.getColumnKey(column);
        Comparable rowKey = dataset.getRowKey(row);
        double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
        updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), dataset.getEndValue(row, column, subinterval).doubleValue(), datasetIndex, xx, translatedValue1, plot.getOrientation());
    }