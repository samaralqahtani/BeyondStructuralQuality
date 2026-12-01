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
    double rectY = calculateBarY(domainAxis, dataArea, xAxisLocation, column, state, visibleRow);

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double value = meanValue.doubleValue();
    double base = calculateBase(value);
    if (base == Double.NaN) {
        return; // bar is not visible
    }

    value = clipValue(value);

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double rectX = calculateBarX(rangeAxis, dataArea, yAxisLocation, base, value);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(rangeAxis.valueToJava2D(value, dataArea, yAxisLocation) -
                                rangeAxis.valueToJava2D(base, dataArea, yAxisLocation));

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    drawBar(g2, row, column, bar);
    drawBarOutline(g2, state, row, column, bar);
    drawErrorIndicator(g2, dataset, rangeAxis, dataArea, yAxisLocation, meanValue, rectY, rectHeight, row, column);
    drawItemLabel(g2, dataset, row, column, plot, bar, value);
    addEntity(state, dataset, row, column, bar);
}

private double calculateBarY(CategoryAxis domainAxis, Rectangle2D dataArea, RectangleEdge xAxisLocation,
                             int column, CategoryItemRendererState state, int visibleRow) {
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    int seriesCount = state.getVisibleSeriesCount() >= 0 ? state.getVisibleSeriesCount() : getRowCount();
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
        if (value >= uclip) {
            return Double.NaN;
        }
        return uclip;
    } else if (lclip <= 0.0) {
        return 0.0;
    } else {
        if (value <= lclip) {
            return Double.NaN;
        }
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

private double calculateBarX(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge yAxisLocation,
                             double base, double value) {
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    return Math.min(transY2, transY1);
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar) {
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

private void drawErrorIndicator(Graphics2D g2, StatisticalCategoryDataset dataset, ValueAxis rangeAxis,
                                Rectangle2D dataArea, RectangleEdge yAxisLocation, Number meanValue,
                                double rectY, double rectHeight, int row, int column) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);

        g2.setPaint(this.errorIndicatorPaint != null ? this.errorIndicatorPaint : getItemOutlinePaint(row, column));
        g2.setStroke(this.errorIndicatorStroke != null ? this.errorIndicatorStroke : getItemOutlineStroke(row, column));

        drawErrorLines(g2, lowVal, highVal, rectY, rectHeight);
    }
}

private void drawErrorLines(Graphics2D g2, double lowVal, double highVal, double rectY, double rectHeight) {
    Line2D line = new Line2D.Double(lowVal, rectY + rectHeight / 2.0d, highVal, rectY + rectHeight / 2.0d);
    g2.draw(line);
    line = new Line2D.Double(highVal, rectY + rectHeight * 0.25, highVal, rectY + rectHeight * 0.75);
    g2.draw(line);
    line = new Line2D.Double(lowVal, rectY + rectHeight * 0.25, lowVal, rectY + rectHeight * 0.75);
    g2.draw(line);
}

private void drawItemLabel(Graphics2D g2, StatisticalCategoryDataset dataset, int row, int column,
                           CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addEntity(CategoryItemRendererState state, StatisticalCategoryDataset dataset,
                       int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}