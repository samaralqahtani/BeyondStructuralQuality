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

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectY = calculateBarY(domainAxis, dataArea, xAxisLocation, column, visibleRow, state);

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double value = meanValue.doubleValue();
    double base = calculateBase(value);
    if (base == Double.NaN) {
        return; // bar is not visible
    }

    double rectX = calculateBarX(rangeAxis, dataArea, plot.getRangeAxisEdge(), base, value);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge()) - 
                                rangeAxis.valueToJava2D(base, dataArea, plot.getRangeAxisEdge()));

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    drawBar(g2, bar, row, column);
    drawErrorIndicator(g2, dataset, rangeAxis, dataArea, plot.getRangeAxisEdge(), meanValue, rectY, rectHeight, row, column);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    addEntityIfRequired(state, dataset, row, column, bar);
}

private double calculateBarY(CategoryAxis domainAxis, Rectangle2D dataArea, RectangleEdge xAxisLocation, 
                             int column, int visibleRow, CategoryItemRendererState state) {
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = Math.max(state.getVisibleSeriesCount(), getRowCount());
    int categoryCount = getColumnCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectY += visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectY += visibleRow * state.getBarWidth();
    }
    return rectY;
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) return Double.NaN;
        return Math.max(value, lclip);
    } else if (lclip <= 0.0) {
        return Math.min(Math.max(value, lclip), uclip);
    } else {
        if (value <= lclip) return Double.NaN;
        return Math.min(value, uclip);
    }
}

private double calculateBarX(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge yAxisLocation, 
                             double base, double value) {
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    return Math.min(transY2, transY1);
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();
    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (isDrawBarOutline() && bar.getHeight() > BAR_OUTLINE_WIDTH_THRESHOLD) {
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
                                double rectY, double rectHeight, int row, int column) {
    Number stdDev = dataset.getStdDevValue(row, column);
    if (stdDev != null) {
        double valueDelta = stdDev.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);

        g2.setPaint(errorIndicatorPaint != null ? errorIndicatorPaint : getItemOutlinePaint(row, column));
        g2.setStroke(errorIndicatorStroke != null ? errorIndicatorStroke : getItemOutlineStroke(row, column));

        drawErrorLines(g2, lowVal, highVal, rectY, rectHeight);
    }
}

private void drawErrorLines(Graphics2D g2, double lowVal, double highVal, double rectY, double rectHeight) {
    double midY = rectY + rectHeight / 2.0;
    g2.draw(new Line2D.Double(lowVal, midY, highVal, midY));
    g2.draw(new Line2D.Double(highVal, rectY + rectHeight * 0.25, highVal, rectY + rectHeight * 0.75));
    g2.draw(new Line2D.Double(lowVal, rectY + rectHeight * 0.25, lowVal, rectY + rectHeight * 0.75));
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