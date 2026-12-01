protected void drawVerticalItem(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int visibleRow,
                                int row,
                                int column) {

    double rectX = calculateRectX(plot, dataArea, domainAxis, state, visibleRow, column);
    double base = 0.0;
    double value = calculateValue(dataset, row, column, base);

    if (value == base) {
        return; // bar is not visible
    }

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, state, bar);

    drawStandardDeviationLines(g2, row, column, dataset, yAxisLocation, dataArea, rectX, rectWidth, rangeAxis);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    addEntityItem(state, dataset, row, column, bar);
}

private double calculateRectX(CategoryPlot plot, Rectangle2D dataArea, CategoryAxis domainAxis, CategoryItemRendererState state, int visibleRow, int column) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectX = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = getSeriesCount(state);
    int categoryCount = getColumnCount();
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectX = rectX + visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectX = rectX + visibleRow * state.getBarWidth();
    }
    return rectX;
}

private int getSeriesCount(CategoryItemRendererState state) {
    return state.getVisibleSeriesCount() >= 0 ? state.getVisibleSeriesCount() : getRowCount();
}

private double calculateValue(StatisticalCategoryDataset dataset, int row, int column, double base) {
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return base;
    }

    double value = meanValue.doubleValue();
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return base; // bar is not visible
        }
        base = uclip;
        if (value <= lclip) {
            value = lclip;
        }
    } else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            value = uclip;
        } else {
            if (value <= lclip) {
                value = lclip;
            }
        }
    } else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return base; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
            value = uclip;
        }
    }
    return value;
}

private void drawBarOutline(Graphics2D g2, int row, int column, CategoryItemRendererState state, Rectangle2D bar) {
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

private void drawStandardDeviationLines(Graphics2D g2, int row, int column, StatisticalCategoryDataset dataset, RectangleEdge yAxisLocation, Rectangle2D dataArea, double rectX, double rectWidth, ValueAxis rangeAxis) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        Number meanValue = dataset.getMeanValue(row, column);
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);

        if (this.errorIndicatorPaint != null) {
            g2.setPaint(this.errorIndicatorPaint);
        } else {
            g2.setPaint(getItemOutlinePaint(row, column));
        }
        if (this.errorIndicatorStroke != null) {
            g2.setStroke(this.errorIndicatorStroke);
        } else {
            g2.setStroke(getItemOutlineStroke(row, column));
        }

        drawLine(g2, rectX + rectWidth / 2.0d, lowVal, highVal);
        drawLine(g2, rectX + rectWidth / 2.0d - 5.0d, highVal, rectX + rectWidth / 2.0d + 5.0d, highVal);
        drawLine(g2, rectX + rectWidth / 2.0d - 5.0d, lowVal, rectX + rectWidth / 2.0d + 5.0d, lowVal);
    }
}

private void drawLine(Graphics2D g2, double x1, double y1, double x2, double y2) {
    Line2D line = new Line2D.Double(x1, y1, x2, y2);
    g2.draw(line);
}

private void addEntityItem(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}