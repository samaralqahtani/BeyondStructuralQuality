protected void drawVerticalItem(Graphics2D g2,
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

    BarDimensions barDims = calculateBarDimensions(domainAxis, dataArea, plot, state, column);
    BarValues barValues = calculateBarValues(dataValue, rangeAxis, dataArea, plot, barDims.base);

    Rectangle2D bar = createBarRectangle(barDims, barValues, row);
    
    drawBar(g2, bar, row, column);
    drawBarOutline(g2, state, bar, row, column);
    drawBarLabels(g2, dataset, row, column, plot, rangeAxis, dataArea, bar, barValues);
    collectEntities(state, dataset, row, column, bar);
}

private BarDimensions calculateBarDimensions(CategoryAxis domainAxis, 
                                           Rectangle2D dataArea, 
                                           CategoryPlot plot, 
                                           CategoryItemRendererState state, 
                                           int column) {
    double rectX = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    int seriesCount = getRowCount();
    double rectWidth = state.getBarWidth();
    double widthFactor = getWidthFactor(row);
    rectWidth = widthFactor * state.getBarWidth();
    rectX = rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;
    
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }

    return new BarDimensions(rectX, rectWidth, shift, seriesCount);
}

private double getWidthFactor(int row) {
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        return seriesBarWidth;
    }
    return 1.0;
}

private BarValues calculateBarValues(Number dataValue, ValueAxis rangeAxis, 
                                   Rectangle2D dataArea, CategoryPlot plot, 
                                   double base) {
    double value = dataValue.doubleValue();
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();
    
    // Clip the value based on the axis bounds
    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            value = Double.NaN; // Not visible
        } else {
            base = upperClip;
            if (value <= lowerClip) {
                value = lowerClip;
            }
        }
    } else if (lowerClip <= 0.0) {
        if (value >= upperClip) {
            value = upperClip;
        } else if (value <= lowerClip) {
            value = lowerClip;
        }
    } else {
        if (value <= lowerClip) {
            value = Double.NaN; // Not visible
        } else {
            base = lowerClip;
            if (value >= upperClip) {
                value = upperClip;
            }
        }
    }
    
    if (Double.isNaN(value)) {
        return new BarValues(Double.NaN, Double.NaN, 0, 0);
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    return new BarValues(rectY, rectHeight, base, value);
}

private Rectangle2D createBarRectangle(BarDimensions dims, BarValues values, int row) {
    if (Double.isNaN(values.rectY)) {
        return new Rectangle2D.Double(0, 0, 0, 0); // Invisible bar
    }
    
    double adjustedX = dims.rectX + ((dims.seriesCount - 1 - row) * dims.shift);
    double adjustedWidth = dims.rectWidth - (dims.seriesCount - 1 - row) * dims.shift * 2;
    
    return new Rectangle2D.Double(adjustedX, values.rectY, adjustedWidth, values.rectHeight);
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    if (bar.getWidth() <= 0 || bar.getHeight() <= 0) {
        return;
    }
    
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, 
                           Rectangle2D bar, int row, int column) {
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

private void drawBarLabels(Graphics2D g2, CategoryDataset dataset, int row, int column, 
                          CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, 
                          Rectangle2D bar, BarValues values) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        RectangleEdge edge = plot.getRangeAxisEdge();
        double transX1 = rangeAxis.valueToJava2D(values.base, dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(values.value, dataArea, edge);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntities(CategoryItemRendererState state, CategoryDataset dataset, 
                            int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarDimensions {
    final double rectX;
    final double rectWidth;
    final double shift;
    final int seriesCount;
    
    BarDimensions(double rectX, double rectWidth, double shift, int seriesCount) {
        this.rectX = rectX;
        this.rectWidth = rectWidth;
        this.shift = shift;
        this.seriesCount = seriesCount;
    }
}

private static class BarValues {
    final double rectY;
    final double rectHeight;
    final double base;
    final double value;
    
    BarValues(double rectY, double rectHeight, double base, double value) {
        this.rectY = rectY;
        this.rectHeight = rectHeight;
        this.base = base;
        this.value = value;
    }
}