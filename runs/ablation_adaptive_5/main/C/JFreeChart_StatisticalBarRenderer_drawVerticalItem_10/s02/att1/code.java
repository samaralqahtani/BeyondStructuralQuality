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

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double[] barValues = calculateVerticalBarValues(meanValue.doubleValue());
    if (barValues == null) {
        return;
    }

    double rectX = calculateVerticalBarX(state, dataArea, plot, domainAxis,
            visibleRow, column);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Rectangle2D bar = createVerticalBar(state, dataArea, rangeAxis,
            rangeAxisEdge, rectX, barValues[0], barValues[1]);

    drawBar(g2, state, bar, row, column);
    drawVerticalErrorIndicator(g2, dataArea, rangeAxis, rangeAxisEdge,
            dataset, meanValue.doubleValue(), bar, row, column);
    drawVerticalItemLabel(g2, dataset, plot, bar, barValues[1], row, column);
    addEntity(state, dataset, bar, row, column);
}

private double calculateVerticalBarX(CategoryItemRendererState state,
                                     Rectangle2D dataArea,
                                     CategoryPlot plot,
                                     CategoryAxis domainAxis,
                                     int visibleRow,
                                     int column) {

    double rectX = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());
    int seriesCount = state.getVisibleSeriesCount();

    if (seriesCount < 0) {
        seriesCount = getRowCount();
    }
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin()
                / (getColumnCount() * (seriesCount - 1));
        return rectX + visibleRow * (state.getBarWidth() + seriesGap);
    }
    return rectX + visibleRow * state.getBarWidth();
}

private double[] calculateVerticalBarValues(double value) {
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();
    double base = 0.0;

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return null;
        }
        base = upperClip;
        if (value <= lowerClip) {
            value = lowerClip;
        }
    }
    else if (lowerClip <= 0.0) {
        value = Math.max(lowerClip, Math.min(value, upperClip));
    }
    else {
        if (value <= lowerClip) {
            return null;
        }
        base = lowerClip;
        if (value >= upperClip) {
            value = upperClip;
        }
    }

    return new double[] {base, value};
}

private Rectangle2D createVerticalBar(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      ValueAxis rangeAxis,
                                      RectangleEdge rangeAxisEdge,
                                      double rectX,
                                      double base,
                                      double value) {

    double translatedBase = rangeAxis.valueToJava2D(base, dataArea,
            rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(value, dataArea,
            rangeAxisEdge);

    return new Rectangle2D.Double(
            rectX,
            Math.min(translatedBase, translatedValue),
            state.getBarWidth(),
            Math.abs(translatedValue - translatedBase));
}

private void drawBar(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D bar,
                     int row,
                     int column) {

    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();

    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }

    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, row, column);
    }
}

private void drawBarOutline(Graphics2D g2,
                            Rectangle2D bar,
                            int row,
                            int column) {

    Stroke stroke = getItemOutlineStroke(row, column);
    Paint paint = getItemOutlinePaint(row, column);

    if (stroke != null && paint != null) {
        g2.setStroke(stroke);
        g2.setPaint(paint);
        g2.draw(bar);
    }
}

private void drawVerticalErrorIndicator(Graphics2D g2,
                                        Rectangle2D dataArea,
                                        ValueAxis rangeAxis,
                                        RectangleEdge rangeAxisEdge,
                                        StatisticalCategoryDataset dataset,
                                        double mean,
                                        Rectangle2D bar,
                                        int row,
                                        int column) {

    Number deviation = dataset.getStdDevValue(row, column);
    if (deviation == null) {
        return;
    }

    double delta = deviation.doubleValue();
    double high = rangeAxis.valueToJava2D(mean + delta, dataArea,
            rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(mean - delta, dataArea,
            rangeAxisEdge);
    double center = bar.getCenterX();

    setErrorIndicatorStyle(g2, row, column);
    g2.draw(new Line2D.Double(center, low, center, high));
    g2.draw(new Line2D.Double(center - 5.0, high, center + 5.0, high));
    g2.draw(new Line2D.Double(center - 5.0, low, center + 5.0, low));
}

private void setErrorIndicatorStyle(Graphics2D g2, int row, int column) {
    Paint paint = this.errorIndicatorPaint;
    Stroke stroke = this.errorIndicatorStroke;

    if (paint == null) {
        paint = getItemOutlinePaint(row, column);
    }
    if (stroke == null) {
        stroke = getItemOutlineStroke(row, column);
    }

    g2.setPaint(paint);
    g2.setStroke(stroke);
}

private void drawVerticalItemLabel(Graphics2D g2,
                                   StatisticalCategoryDataset dataset,
                                   CategoryPlot plot,
                                   Rectangle2D bar,
                                   double value,
                                   int row,
                                   int column) {

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void addEntity(CategoryItemRendererState state,
                       StatisticalCategoryDataset dataset,
                       Rectangle2D bar,
                       int row,
                       int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}