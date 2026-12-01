protected void drawHorizontalItem(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  StatisticalCategoryDataset dataset,
                                  int visibleRow,
                                  int row,
                                  int column) {

    double rectY = calculateRectY(domainAxis, dataArea, plot, visibleRow, state, column);
    double value = calculateValue(dataset, row, column);
    if (value == Double.NaN) {
        return;
    }

    double rectX = calculateRectX(rangeAxis, dataArea, plot, value);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(value - getLowerClip());

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    Paint itemPaint = getItemPaint(row, column);
    itemPaint = transformGradientPaint(itemPaint, bar);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, bar, state);
    drawStandardDeviationLines(g2, dataset, row, column, rangeAxis, dataArea, plot, rectY, rectHeight);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateRectY(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int visibleRow, CategoryItemRendererState state, int column) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = state.getVisibleSeriesCount() >= 0 ? state.getVisibleSeriesCount() : getRowCount();
    int categoryCount = getColumnCount();
    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectY = rectY + visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectY = rectY + visibleRow * state.getBarWidth();
    }
    return rectY;
}

private double calculateValue(StatisticalCategoryDataset dataset, int row, int column) {
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return Double.NaN;
    }
    double value = meanValue.doubleValue();
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    if (uclip <= 0.0) {
        if (value >= uclip) {
            return Double.NaN;
        }
        if (value <= lclip) {
            value = lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            value = uclip;
        } else if (value <= lclip) {
            value = lclip;
        }
    } else {
        if (value <= lclip) {
            return Double.NaN;
        }
        if (value >= uclip) {
            value = uclip;
        }
    }
    return value;
}

private double calculateRectX(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value) {
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(getLowerClip(), dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    return Math.min(transY2, transY1);
}

private Paint transformGradientPaint(Paint itemPaint, Rectangle2D bar) {
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    return itemPaint;
}

private void drawBarOutline(Graphics2D g2, int row, int column, Rectangle2D bar, CategoryItemRendererState state) {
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

private void drawStandardDeviationLines(Graphics2D g2, StatisticalCategoryDataset dataset, int row, int column, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double rectY, double rectHeight) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        double highVal = rangeAxis.valueToJava2D(dataset.getMeanValue(row, column).doubleValue() + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(dataset.getMeanValue(row, column).doubleValue() - valueDelta, dataArea, yAxisLocation);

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
        Line2D line = null;
        line = new Line2D.Double(lowVal, rectY + rectHeight / 2.0d, highVal, rectY + rectHeight / 2.0d);
        g2.draw(line);
        line = new Line2D.Double(highVal, rectY + rectHeight * 0.25, highVal, rectY + rectHeight * 0.75);
        g2.draw(line);
        line = new Line2D.Double(lowVal, rectY + rectHeight * 0.25, lowVal, rectY + rectHeight * 0.75);
        g2.draw(line);
    }
}