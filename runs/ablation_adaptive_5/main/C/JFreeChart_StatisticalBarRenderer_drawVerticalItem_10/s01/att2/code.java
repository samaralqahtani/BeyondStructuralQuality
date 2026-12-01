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

    double[] barValues = clipVerticalBarValue(meanValue.doubleValue());
    if (barValues == null) {
        return;
    }

    double barX = calculateVerticalBarX(state, dataArea, plot, domainAxis,
            visibleRow, column);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Rectangle2D bar = createVerticalBar(barX, state.getBarWidth(),
            barValues[0], barValues[1], rangeAxis, dataArea, rangeAxisEdge);

    paintVerticalBar(g2, state, bar, row, column);
    paintVerticalErrorIndicator(g2, dataset, row, column,
            meanValue.doubleValue(), bar, rangeAxis, dataArea, rangeAxisEdge);
    paintVerticalItemLabel(g2, dataset, row, column, plot, bar, barValues[1]);
    addVerticalItemEntity(state, dataset, row, column, bar);
}

private double calculateVerticalBarX(CategoryItemRendererState state,
                                     Rectangle2D dataArea,
                                     CategoryPlot plot,
                                     CategoryAxis domainAxis,
                                     int visibleRow,
                                     int column) {

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    double barX = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, domainAxisEdge);

    int seriesCount = state.getVisibleSeriesCount();
    if (seriesCount < 0) {
        seriesCount = getRowCount();
    }

    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin()
                / (getColumnCount() * (seriesCount - 1));
        return barX + visibleRow * (state.getBarWidth() + seriesGap);
    }

    return barX + visibleRow * state.getBarWidth();
}

private double[] clipVerticalBarValue(double value) {
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();
    double base = 0.0;

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return null;
        }
        base = upperClip;
        value = Math.max(value, lowerClip);
    }
    else if (lowerClip <= 0.0) {
        value = Math.max(lowerClip, Math.min(value, upperClip));
    }
    else {
        if (value <= lowerClip) {
            return null;
        }
        base = lowerClip;
        value = Math.min(value, upperClip);
    }

    return new double[] {base, value};
}

private Rectangle2D createVerticalBar(double barX,
                                      double barWidth,
                                      double base,
                                      double value,
                                      ValueAxis rangeAxis,
                                      Rectangle2D dataArea,
                                      RectangleEdge rangeAxisEdge) {

    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            value, dataArea, rangeAxisEdge);

    return new Rectangle2D.Double(
            barX,
            Math.min(translatedBase, translatedValue),
            barWidth,
            Math.abs(translatedValue - translatedBase));
}

private void paintVerticalBar(Graphics2D g2,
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
        paintVerticalBarOutline(g2, bar, row, column);
    }
}

private void paintVerticalBarOutline(Graphics2D g2,
                                     Rectangle2D bar,
                                     int row,
                                     int column) {

    Stroke outlineStroke = getItemOutlineStroke(row, column);
    Paint outlinePaint = getItemOutlinePaint(row, column);
    if (outlineStroke != null && outlinePaint != null) {
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(bar);
    }
}

private void paintVerticalErrorIndicator(Graphics2D g2,
                                         StatisticalCategoryDataset dataset,
                                         int row,
                                         int column,
                                         double mean,
                                         Rectangle2D bar,
                                         ValueAxis rangeAxis,
                                         Rectangle2D dataArea,
                                         RectangleEdge rangeAxisEdge) {

    Number deviation = dataset.getStdDevValue(row, column);
    if (deviation == null) {
        return;
    }

    double delta = deviation.doubleValue();
    double high = rangeAxis.valueToJava2D(
            mean + delta, dataArea, rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(
            mean - delta, dataArea, rangeAxisEdge);
    double centerX = bar.getCenterX();

    applyErrorIndicatorStyle(g2, row, column);

    g2.draw(new Line2D.Double(centerX, low, centerX, high));
    g2.draw(new Line2D.Double(
            centerX - 5.0, high, centerX + 5.0, high));
    g2.draw(new Line2D.Double(
            centerX - 5.0, low, centerX + 5.0, low));
}

private void applyErrorIndicatorStyle(Graphics2D g2,
                                      int row,
                                      int column) {

    Paint paint = this.errorIndicatorPaint;
    if (paint == null) {
        paint = getItemOutlinePaint(row, column);
    }
    g2.setPaint(paint);

    Stroke stroke = this.errorIndicatorStroke;
    if (stroke == null) {
        stroke = getItemOutlineStroke(row, column);
    }
    g2.setStroke(stroke);
}

private void paintVerticalItemLabel(Graphics2D g2,
                                    StatisticalCategoryDataset dataset,
                                    int row,
                                    int column,
                                    CategoryPlot plot,
                                    Rectangle2D bar,
                                    double value) {

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void addVerticalItemEntity(CategoryItemRendererState state,
                                   StatisticalCategoryDataset dataset,
                                   int row,
                                   int column,
                                   Rectangle2D bar) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}