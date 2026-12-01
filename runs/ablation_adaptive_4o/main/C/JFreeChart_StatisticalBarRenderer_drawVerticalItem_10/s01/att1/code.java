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

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectX = calculateBarX(domainAxis, dataArea, xAxisLocation, state, visibleRow, column);

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double value = meanValue.doubleValue();
    double base = calculateBase(value);
    if (base == Double.NaN) {
        return;
    }

    value = clipValue(value);

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    drawBar(g2, bar, row, column);

    drawErrorIndicator(g2, dataset, rangeAxis, dataArea, yAxisLocation, meanValue, rectX, rectWidth, row, column);

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);

    addEntityIfRequired(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, Rectangle2D dataArea, RectangleEdge xAxisLocation,
                             CategoryItemRendererState state, int visibleRow, int column) {
    double rectX = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = Math.max(state.getVisibleSeriesCount(), getRowCount());
    int categoryCount = getColumnCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectX += visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectX += visibleRow * state.getBarWidth();
    }

    return rectX;
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) return Double.NaN;
        return uclip;
    } else if (lclip <= 0.0) {
        return 0.0;
    } else {
        if (value <= lclip) return Double.NaN;
        return lclip;
    }
}

private double clipValue(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (value >= uclip) {
        return uclip;
    } else if (value <= lclip) {
        return lclip;
    }
    return value;
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();
    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (isDrawBarOutline() && bar.getWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void drawErrorIndicator(Graphics2D g2, StatisticalCategoryDataset dataset, ValueAxis rangeAxis,
                                Rectangle2D dataArea, RectangleEdge yAxisLocation, Number meanValue,
                                double rectX, double rectWidth, int row, int column) {
    Number stdDev = dataset.getStdDevValue(row, column);
    if (stdDev == null) {
        return;
    }

    double valueDelta = stdDev.doubleValue();
    double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
    double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);

    g2.setPaint(errorIndicatorPaint != null ? errorIndicatorPaint : getItemOutlinePaint(row, column));
    g2.setStroke(errorIndicatorStroke != null ? errorIndicatorStroke : getItemOutlineStroke(row, column));

    double centerX = rectX + rectWidth / 2.0;
    drawErrorLine(g2, centerX, lowVal, highVal);
}

private void drawErrorLine(Graphics2D g2, double centerX, double lowVal, double highVal) {
    Line2D line = new Line2D.Double(centerX, lowVal, centerX, highVal);
    g2.draw(line);

    line = new Line2D.Double(centerX - 5.0, highVal, centerX + 5.0, highVal);
    g2.draw(line);

    line = new Line2D.Double(centerX - 5.0, lowVal, centerX + 5.0, lowVal);
    g2.draw(line);
}

private void drawItemLabelIfVisible(Graphics2D g2, StatisticalCategoryDataset dataset, int row, int column,
                                    CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void addEntityIfRequired(CategoryItemRendererState state, StatisticalCategoryDataset dataset,
                                 int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}