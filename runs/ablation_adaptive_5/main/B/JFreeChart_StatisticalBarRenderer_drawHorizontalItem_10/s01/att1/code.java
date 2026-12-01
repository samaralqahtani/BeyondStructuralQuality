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

    Number mean = dataset.getMeanValue(row, column);
    if (mean == null) {
        return;
    }

    double[] barValues = clipHorizontalValue(mean.doubleValue());
    if (barValues == null) {
        return;
    }

    double barY = calculateHorizontalBarY(state, dataArea, plot,
            domainAxis, visibleRow, column);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Rectangle2D bar = createHorizontalBar(state, dataArea, rangeAxis,
            rangeAxisEdge, barY, barValues[0], barValues[1]);

    drawHorizontalBar(g2, state, bar, row, column);
    drawHorizontalErrorIndicator(g2, dataArea, rangeAxis, rangeAxisEdge,
            dataset, mean.doubleValue(), bar, row, column);
    drawHorizontalItemLabel(g2, dataset, plot, bar, barValues[1],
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
    double barY = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, domainAxisEdge);

    int seriesCount = state.getVisibleSeriesCount();
    if (seriesCount < 0) {
        seriesCount = getRowCount();
    }

    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin()
                / (getColumnCount() * (seriesCount - 1));
        return barY + visibleRow * (state.getBarWidth() + seriesGap);
    }

    return barY + visibleRow * state.getBarWidth();
}

private double[] clipHorizontalValue(double value) {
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

private Rectangle2D createHorizontalBar(CategoryItemRendererState state,
                                        Rectangle2D dataArea,
                                        ValueAxis rangeAxis,
                                        RectangleEdge rangeAxisEdge,
                                        double barY,
                                        double base,
                                        double value) {
    double translatedBase = rangeAxis.valueToJava2D(base, dataArea,
            rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(value, dataArea,
            rangeAxisEdge);

    return new Rectangle2D.Double(
            Math.min(translatedBase, translatedValue),
            barY,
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

    Paint indicatorPaint = this.errorIndicatorPaint;
    if (indicatorPaint == null) {
        indicatorPaint = getItemOutlinePaint(row, column);
    }
    g2.setPaint(indicatorPaint);

    Stroke indicatorStroke = this.errorIndicatorStroke;
    if (indicatorStroke == null) {
        indicatorStroke = getItemOutlineStroke(row, column);
    }
    g2.setStroke(indicatorStroke);

    double centerY = bar.getCenterY();
    double capTop = bar.getY() + bar.getHeight() * 0.25;
    double capBottom = bar.getY() + bar.getHeight() * 0.75;

    g2.draw(new Line2D.Double(low, centerY, high, centerY));
    g2.draw(new Line2D.Double(high, capTop, high, capBottom));
    g2.draw(new Line2D.Double(low, capTop, low, capBottom));
}

private void drawHorizontalItemLabel(Graphics2D g2,
                                     StatisticalCategoryDataset dataset,
                                     CategoryPlot plot,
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