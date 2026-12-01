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

    BarDimensions dimensions = calculateBarDimensions(dataArea, plot, domainAxis, 
                                                     rangeAxis, dataset, row, column, dataValue);
    
    Rectangle2D bar = createBarRectangle(dimensions, state, row);
    
    drawBar(g2, bar, row, column);
    drawBarOutline(g2, bar, state, row, column);
    drawItemLabels(g2, dataArea, plot, rangeAxis, dataset, row, column, bar, dimensions);
    collectEntities(state, dataset, row, column, bar);
}

private BarDimensions calculateBarDimensions(Rectangle2D dataArea, CategoryPlot plot,
                                           CategoryAxis domainAxis, ValueAxis rangeAxis,
                                           CategoryDataset dataset, int row, int column,
                                           Number dataValue) {
    double rectX = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - getState().getBarWidth() / 2.0;

    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    ClipBounds clipBounds = calculateClipBounds(value, lclip, uclip);
    if (clipBounds.shouldSkip) {
        return null;
    }
    
    base = clipBounds.base;
    value = clipBounds.clippedValue;

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    return new BarDimensions(rectX, rectY, getState().getBarWidth(), rectHeight, edge, base);
}

private ClipBounds calculateClipBounds(double value, double lclip, double uclip) {
    if (uclip <= 0.0) {
        if (value >= uclip) {
            return new ClipBounds(true, 0, 0);
        }
        double base = uclip;
        double clippedValue = value <= lclip ? lclip : value;
        return new ClipBounds(false, base, clippedValue);
    } else if (lclip <= 0.0) {
        double clippedValue = value;
        if (value >= uclip) {
            clippedValue = uclip;
        } else if (value <= lclip) {
            clippedValue = lclip;
        }
        return new ClipBounds(false, 0, clippedValue);
    } else {
        if (value <= lclip) {
            return new ClipBounds(true, 0, 0);
        }
        double base = getLowerClip();
        double clippedValue = value >= uclip ? uclip : value;
        return new ClipBounds(false, base, clippedValue);
    }
}

private Rectangle2D createBarRectangle(BarDimensions dimensions, 
                                      CategoryItemRendererState state, int row) {
    int seriesCount = getRowCount();
    double rectWidth = calculateBarWidth(state, row);
    double shift = calculateShift(seriesCount, rectWidth);
    
    double adjustedX = dimensions.x + ((seriesCount - 1 - row) * shift);
    double adjustedWidth = rectWidth - (seriesCount - 1 - row) * shift * 2;
    
    return new Rectangle2D.Double(adjustedX, dimensions.y, adjustedWidth, dimensions.height);
}

private double calculateBarWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double calculateShift(int seriesCount, double rectWidth) {
    if (seriesCount > 1) {
        return rectWidth * 0.20 / (seriesCount - 1);
    }
    return 0.0;
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, 
                           CategoryItemRendererState state, int row, int column) {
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

private void drawItemLabels(Graphics2D g2, Rectangle2D dataArea, CategoryPlot plot,
                           ValueAxis rangeAxis, CategoryDataset dataset, 
                           int row, int column, Rectangle2D bar, BarDimensions dimensions) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        double transX1 = rangeAxis.valueToJava2D(dimensions.base, dataArea, dimensions.edge);
        double transX2 = rangeAxis.valueToJava2D(dimensions.base, dataArea, dimensions.edge);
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
    final double x, y, width, height;
    final RectangleEdge edge;
    final double base;
    
    BarDimensions(double x, double y, double width, double height, 
                 RectangleEdge edge, double base) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.edge = edge;
        this.base = base;
    }
}

private static class ClipBounds {
    final boolean shouldSkip;
    final double base;
    final double clippedValue;
    
    ClipBounds(boolean shouldSkip, double base, double clippedValue) {
        this.shouldSkip = shouldSkip;
        this.base = base;
        this.clippedValue = clippedValue;
    }
}