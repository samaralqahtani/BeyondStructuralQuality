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

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double[] barValues = clipHorizontalBarValue(meanValue.doubleValue());
    if (barValues == null) {
        return;
    }

    double rectY = calculateHorizontalBarY(state, dataArea, plot,
            domainAxis, visibleRow, column);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Rectangle2D bar = createHorizontalBar(state, dataArea, rangeAxis,
            rangeAxisEdge, rectY, barValues[0], barValues[1]);

    drawHorizontalBar(g2, state, bar, row, column);
    drawHorizontalErrorIndicator(g2, dataArea, rangeAxis, rangeAxisEdge,
            dataset, meanValue.doubleValue(), bar, row, column);
    drawHorizontalItemLabel(g2, plot, dataset, bar, barValues[1],
            row, column);
    addHorizontalItemEntity(state, dataset, bar, row, column);
}

private double calculateHorizontalBarY(CategoryItemRendererState state,
                                       Rectangle2D dataArea,
                                       CategoryPlot plot,
                                       CategoryAxis domainAxis,
                                       int visibleRow,
                                       int column) {

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, domainAxisEdge);

    int seriesCount = state.getVisibleSeriesCount();
    if (seriesCount < 0) {
        seriesCount = getRowCount();
    }

    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin()
                / (getColumnCount() * (seriesCount - 1));
        return rectY + visibleRow * (state.getBarWidth() + seriesGap);
    }

    return rectY + visibleRow * state.getBarWidth();
}

private double[] clipHorizontalBarValue(double value) {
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
        if (value >= upperClip) {
            value = upperClip;
        }
        else if (value <= lowerClip) {
            value = lowerClip;
        }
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

private Rectangle2D createHorizontalBar(CategoryItemRendererState state,
                                        Rectangle2D dataArea,
                                        ValueAxis rangeAxis,
                                        RectangleEdge rangeAxisEdge,
                                        double rectY,
                                        double base,
                                        double value) {

    double translatedBase = rangeAxis.valueToJava2D(base, dataArea,
            rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(value, dataArea,
            rangeAxisEdge);

    return new Rectangle2D.Double(
            Math.min(translatedBase, translatedValue),
            rectY,
            Math.abs(translatedValue - translatedBase),
            state.getBarWidth());
}

private void drawHorizontalBar(Graphics2D g2,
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

    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    Stroke outlineStroke = getItemOutlineStroke(row, column);
    Paint outlinePaint = getItemOutlinePaint(row, column);
    if (outlineStroke != null && outlinePaint != null) {
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(bar);
    }
}

private void drawHorizontalErrorIndicator(Graphics2D g2,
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

    Paint paint = this.errorIndicatorPaint;
    if (paint == null) {
        paint = getItemOutlinePaint(row, column);
    }

    Stroke stroke = this.errorIndicatorStroke;
    if (stroke == null) {
        stroke = getItemOutlineStroke(row, column);
    }

    g2.setPaint(paint);
    g2.setStroke(stroke);

    double centerY = bar.getCenterY();
    double upperY = bar.getY() + bar.getHeight() * 0.25;
    double lowerY = bar.getY() + bar.getHeight() * 0.75;

    g2.draw(new Line2D.Double(low, centerY, high, centerY));
    g2.draw(new Line2D.Double(high, upperY, high, lowerY));
    g2.draw(new Line2D.Double(low, upperY, low, lowerY));
}

private void drawHorizontalItemLabel(Graphics2D g2,
                                     CategoryPlot plot,
                                     StatisticalCategoryDataset dataset,
                                     Rectangle2D bar,
                                     double value,
                                     int row,
                                     int column) {

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row,
            column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void addHorizontalItemEntity(CategoryItemRendererState state,
                                     StatisticalCategoryDataset dataset,
                                     Rectangle2D bar,
                                     int row,
                                     int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}