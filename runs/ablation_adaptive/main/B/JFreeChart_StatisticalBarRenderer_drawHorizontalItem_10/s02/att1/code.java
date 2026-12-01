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

    double rectY = calculateRectY(plot, dataArea, domainAxis, visibleRow, column);
    double rectX = calculateRectX(plot, dataArea, rangeAxis, row, column);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(rectX - getLowerClip());

    Rectangle2D bar = new Rectangle2D.Double(Math.min(rectX, getLowerClip()), rectY, rectWidth, rectHeight);
    g2.setPaint(transformGradientPaint(bar, getItemPaint(row, column)));
    g2.fill(bar);

    drawBarOutlineIfVisible(g2, row, column, bar, state);
    drawStandardDeviationLines(g2, dataArea, plot, rangeAxis, row, column, rectY, rectHeight);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar);
    addItemEntityIfVisible(state, dataset, row, column, bar);
}

private double calculateRectY(CategoryPlot plot, Rectangle2D dataArea, CategoryAxis domainAxis, int visibleRow, int column) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = getSeriesCount();
    int categoryCount = getColumnCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectY = rectY + visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectY = rectY + visibleRow * state.getBarWidth();
    }

    return rectY;
}

private double calculateRectX(CategoryPlot plot, Rectangle2D dataArea, ValueAxis rangeAxis, int row, int column) {
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }
    double value = meanValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return; // bar is not visible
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
            return; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
            value = uclip;
        }
    }

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    return Math.min(transY2, transY1);
}

private Paint transformGradientPaint(Rectangle2D bar, Paint itemPaint) {
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    return itemPaint;
}

private void drawBarOutlineIfVisible(Graphics2D g2, int row, int column, Rectangle2D bar, CategoryItemRendererState state) {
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

private void drawStandardDeviationLines(Graphics2D g2, Rectangle2D dataArea, CategoryPlot plot, ValueAxis rangeAxis, int row, int column, double rectY, double rectHeight) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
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
        drawLine(g2, lowVal, rectY + rectHeight / 2.0d, highVal, rectY + rectHeight / 2.0d);
        drawLine(g2, highVal, rectY + rectHeight * 0.25, highVal, rectY + rectHeight * 0.75);
        drawLine(g2, lowVal, rectY + rectHeight * 0.25, lowVal, rectY + rectHeight * 0.75);
    }
}

private void drawLine(Graphics2D g2, double x1, double y1, double x2, double y2) {
    Line2D line = new Line2D.Double(x1, y1, x2, y2);
    g2.draw(line);
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntityIfVisible(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}