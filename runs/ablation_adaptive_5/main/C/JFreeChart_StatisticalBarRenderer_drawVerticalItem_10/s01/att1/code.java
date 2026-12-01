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

    double[] barValues = clipVerticalBar(meanValue.doubleValue());
    if (barValues == null) {
        return;
    }

    double rectX = calculateBarW0(plot, PlotOrientation.VERTICAL, dataArea,
            domainAxis, state, visibleRow, column);
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Rectangle2D bar = createVerticalBar(rectX, state.getBarWidth(),
            barValues[0], barValues[1], rangeAxis, dataArea, rangeAxisEdge);

    drawBar(g2, state, bar, row, column);
    drawVerticalErrorIndicator(g2, dataset, row, column, meanValue.doubleValue(),
            bar, rangeAxis, dataArea, rangeAxisEdge);
    drawVerticalItemLabel(g2, dataset, row, column, plot, bar, barValues[1]);
    addEntity(state, dataset, row, column, bar);
}

private double[] clipVerticalBar(double value) {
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

private Rectangle2D createVerticalBar(double rectX,
                                      double rectWidth,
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
            rectX,
            Math.min(translatedBase, translatedValue),
            rectWidth,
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

    drawErrorIndicatorLine(g2, centerX, low, centerX, high);
    drawErrorIndicatorLine(g2, centerX - 5.0, high, centerX + 5.0, high);
    drawErrorIndicatorLine(g2, centerX - 5.0, low, centerX + 5.0, low);
}

private void drawErrorIndicatorLine(Graphics2D g2,
                                    double x1,
                                    double y1,
                                    double x2,
                                    double y2) {
    g2.draw(new Line2D.Double(x1, y1, x2, y2));
}

private void drawVerticalItemLabel(Graphics2D g2,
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

private void addEntity(CategoryItemRendererState state,
                       StatisticalCategoryDataset dataset,
                       int row,
                       int column,
                       Rectangle2D bar) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}