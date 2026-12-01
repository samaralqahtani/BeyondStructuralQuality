protected void drawHorizontalItem(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  CategoryDataset dataset,
                                  int row,
                                  int column) {

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    ClippedBarValues values = clipHorizontalBarValue(dataValue.doubleValue());
    if (values == null) {
        return;
    }

    HorizontalBarGeometry geometry = createHorizontalBarGeometry(
            values, state, dataArea, plot, domainAxis, rangeAxis, row, column);

    Rectangle2D bar = geometry.getBar();
    fillHorizontalBar(g2, bar, row, column);
    drawHorizontalBarOutline(g2, state, bar, row, column);
    drawHorizontalBarLabel(
            g2, dataset, plot, bar, geometry.isNegative(), row, column);
    addHorizontalBarEntity(state, dataset, bar, row, column);
}

private ClippedBarValues clipHorizontalBarValue(double value) {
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
    } else if (lowerClip <= 0.0) {
        if (value >= upperClip) {
            value = upperClip;
        } else if (value <= lowerClip) {
            value = lowerClip;
        }
    } else {
        if (value <= lowerClip) {
            return null;
        }
        base = lowerClip;
        if (value >= upperClip) {
            value = upperClip;
        }
    }

    return new ClippedBarValues(base, value);
}

private HorizontalBarGeometry createHorizontalBarGeometry(
        ClippedBarValues values,
        CategoryItemRendererState state,
        Rectangle2D dataArea,
        CategoryPlot plot,
        CategoryAxis domainAxis,
        ValueAxis rangeAxis,
        int row,
        int column) {

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            values.getBase(), dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            values.getValue(), dataArea, rangeEdge);

    double barX = Math.min(translatedBase, translatedValue);
    double barWidth = Math.abs(translatedValue - translatedBase);

    double availableHeight = state.getBarWidth();
    double widthFactor = getSeriesWidthFactor(row);
    double barHeight = widthFactor * availableHeight;

    double barY = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    barY -= barHeight / 2.0;

    int seriesCount = getRowCount();
    double shift = calculateSeriesShift(barHeight, seriesCount);
    double rowOffset = (seriesCount - 1 - row) * shift;

    Rectangle2D bar = new Rectangle2D.Double(
            barX,
            barY + rowOffset,
            barWidth,
            barHeight - (2.0 * rowOffset));

    return new HorizontalBarGeometry(
            bar, translatedBase > translatedValue);
}

private double getSeriesWidthFactor(int row) {
    double seriesBarWidth = getSeriesBarWidth(row);
    return Double.isNaN(seriesBarWidth) ? 1.0 : seriesBarWidth;
}

private double calculateSeriesShift(double barHeight, int seriesCount) {
    return seriesCount > 1
            ? barHeight * 0.20 / (seriesCount - 1)
            : 0.0;
}

private void fillHorizontalBar(Graphics2D g2,
                               Rectangle2D bar,
                               int row,
                               int column) {
    Paint paint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();

    if (transformer != null && paint instanceof GradientPaint) {
        paint = transformer.transform((GradientPaint) paint, bar);
    }

    g2.setPaint(paint);
    g2.fill(bar);
}

private void drawHorizontalBarOutline(Graphics2D g2,
                                      CategoryItemRendererState state,
                                      Rectangle2D bar,
                                      int row,
                                      int column) {
    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    Stroke stroke = getItemOutlineStroke(row, column);
    Paint paint = getItemOutlinePaint(row, column);
    if (stroke == null || paint == null) {
        return;
    }

    g2.setStroke(stroke);
    g2.setPaint(paint);
    g2.draw(bar);
}

private void drawHorizontalBarLabel(Graphics2D g2,
                                    CategoryDataset dataset,
                                    CategoryPlot plot,
                                    Rectangle2D bar,
                                    boolean negative,
                                    int row,
                                    int column) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void addHorizontalBarEntity(CategoryItemRendererState state,
                                    CategoryDataset dataset,
                                    Rectangle2D bar,
                                    int row,
                                    int column) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static final class ClippedBarValues {
    private final double base;
    private final double value;

    private ClippedBarValues(double base, double value) {
        this.base = base;
        this.value = value;
    }

    private double getBase() {
        return this.base;
    }

    private double getValue() {
        return this.value;
    }
}

private static final class HorizontalBarGeometry {
    private final Rectangle2D bar;
    private final boolean negative;

    private HorizontalBarGeometry(Rectangle2D bar, boolean negative) {
        this.bar = bar;
        this.negative = negative;
    }

    private Rectangle2D getBar() {
        return this.bar;
    }

    private boolean isNegative() {
        return this.negative;
    }
}