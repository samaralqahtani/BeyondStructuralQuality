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

    double rectX = calculateRectX(dataArea, plot, domainAxis, visibleRow, column);
    double base = 0.0;
    double value = calculateValue(dataset, row, column, base);

    if (value == base) {
        return;
    }

    double rectY = calculateRectY(dataArea, plot, rangeAxis, value, base);
    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge()) - rectY);

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, state, bar);

    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        drawStandardDeviationLines(g2, row, column, dataArea, plot, rangeAxis, rectWidth, n.doubleValue(), dataset.getMeanValue(row, column).doubleValue());
    }

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateRectX(Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis, int visibleRow, int column) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectX = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = getSeriesCount();
    int categoryCount = getColumnCount();
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectX = rectX + visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectX = rectX + visibleRow * state.getBarWidth();
    }
    return rectX;
}

private double calculateValue(StatisticalCategoryDataset dataset, int row, int column, double base) {
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return base;
    }
    double value = meanValue.doubleValue();
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    if (uclip <= 0.0) {
        if (value >= uclip) {
            return base;
        }
        base = uclip;
        if (value <= lclip) {
            value = lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            value = uclip;
        } else {
            if (value <= lclip) {
                value = lclip;
            }
        }
    } else {
        if (value <= lclip) {
            return base;
        }
        base = getLowerClip();
        if (value >= uclip) {
            value = uclip;
        }
    }
    return value;
}

private double calculateRectY(Rectangle2D dataArea, CategoryPlot plot, ValueAxis rangeAxis, double value, double base) {
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    return Math.min(transY2, transY1);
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

private void drawStandardDeviationLines(Graphics2D g2, int row, int column, Rectangle2D dataArea, CategoryPlot plot, ValueAxis rangeAxis, double rectWidth, double valueDelta, double meanValue) {
    double highVal = rangeAxis.valueToJava2D(meanValue + valueDelta, dataArea, plot.getRangeAxisEdge());
    double lowVal = rangeAxis.valueToJava2D(meanValue - valueDelta, dataArea, plot.getRangeAxisEdge());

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

    drawLine(g2, rectWidth / 2.0d, lowVal, rectWidth / 2.0d, highVal);
    drawLine(g2, rectWidth / 2.0d - 5.0d, highVal, rectWidth / 2.0d + 5.0d, highVal);
    drawLine(g2, rectWidth / 2.0d - 5.0d, lowVal, rectWidth / 2.0d + 5.0d, lowVal);
}

private void drawLine(Graphics2D g2, double x1, double y1, double x2, double y2) {
    Line2D line = new Line2D.Double(x1, y1, x2, y2);
    g2.draw(line);
}

private int getSeriesCount() {
    int seriesCount = state.getVisibleSeriesCount() >= 0 ? state.getVisibleSeriesCount() : getRowCount();
    return seriesCount;
}