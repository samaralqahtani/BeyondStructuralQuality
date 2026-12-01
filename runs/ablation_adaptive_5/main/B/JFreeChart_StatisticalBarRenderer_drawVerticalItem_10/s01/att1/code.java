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

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double rectX = calculateVerticalBarX(state, dataArea, domainAxis,
            domainAxisEdge, visibleRow, column);

    double transY1 = rangeAxis.valueToJava2D(
            barValues[0], dataArea, rangeAxisEdge);
    double transY2 = rangeAxis.valueToJava2D(
            barValues[1], dataArea, rangeAxisEdge);

    Rectangle2D bar = new Rectangle2D.Double(
            rectX,
            Math.min(transY1, transY2),
            state.getBarWidth(),
            Math.abs(transY2 - transY1));

    drawVerticalBar(g2, state, bar, row, column);
    drawVerticalErrorIndicator(g2, rangeAxis, dataArea, rangeAxisEdge,
            dataset, meanValue.doubleValue(), row, column, bar);
    drawVerticalItemLabel(g2, plot, dataset, row, column, bar, barValues[1]);
    addVerticalItemEntity(state, dataset, row, column, bar);
}

private double calculateVerticalBarX(CategoryItemRendererState state,
                                     Rectangle2D dataArea,
                                     CategoryAxis domainAxis,
                                     RectangleEdge axisEdge,
                                     int visibleRow,
                                     int column) {

    double rectX = domainAxis.getCategoryStart(
            column, getColumnCount(), dataArea, axisEdge);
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

private void drawVerticalBar(Graphics2D g2,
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

private void drawVerticalErrorIndicator(Graphics2D g2,
                                        ValueAxis rangeAxis,
                                        Rectangle2D dataArea,
                                        RectangleEdge axisEdge,
                                        StatisticalCategoryDataset dataset,
                                        double mean,
                                        int row,
                                        int column,
                                        Rectangle2D bar) {

    Number deviation = dataset.getStdDevValue(row, column);
    if (deviation == null) {
        return;
    }

    double delta = deviation.doubleValue();
    double high = rangeAxis.valueToJava2D(
            mean + delta, dataArea, axisEdge);
    double low = rangeAxis.valueToJava2D(
            mean - delta, dataArea, axisEdge);
    double centerX = bar.getCenterX();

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
    g2.draw(new Line2D.Double(centerX, low, centerX, high));
    g2.draw(new Line2D.Double(centerX - 5.0, high, centerX + 5.0, high));
    g2.draw(new Line2D.Double(centerX - 5.0, low, centerX + 5.0, low));
}

private void drawVerticalItemLabel(Graphics2D g2,
                                   CategoryPlot plot,
                                   StatisticalCategoryDataset dataset,
                                   int row,
                                   int column,
                                   Rectangle2D bar,
                                   double value) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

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