public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    // Calculate running totals
    double previous = calculatePreviousValue(state, dataset, column);
    double current = calculateCurrentValue(previous, dataset, row, column);
    state.setSeriesRunningTotal(current);

    // Calculate bar dimensions
    BarDimensions barDims = calculateBarDimensions(plot, domainAxis, rangeAxis, 
            dataArea, dataset, row, column, state, previous, current);

    // Determine bar color
    Paint seriesPaint = determineBarPaint(dataset, column, current - previous);
    
    // Apply gradient transformation if needed
    seriesPaint = applyGradientPaintTransformation(seriesPaint, barDims.bar);

    // Draw the bar
    drawBar(g2, barDims.bar, seriesPaint);

    // Draw outline if needed
    drawBarOutline(g2, state, row, column, barDims.bar);

    // Draw labels
    drawBarLabels(g2, dataset, plot, row, column, barDims.bar, current - previous);

    // Add entity for chart interaction
    addBarEntity(state, dataset, row, column, barDims.bar);
}

private double calculatePreviousValue(CategoryItemRendererState state, 
                                     CategoryDataset dataset, int column) {
    if (column == dataset.getColumnCount() - 1) {
        return 0.0;
    }
    return state.getSeriesRunningTotal();
}

private double calculateCurrentValue(double previous, CategoryDataset dataset, 
                                     int row, int column) {
    double current = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        current = previous + n.doubleValue();
    }
    return current;
}

private BarDimensions calculateBarDimensions(CategoryPlot plot,
                                           CategoryAxis domainAxis,
                                           ValueAxis rangeAxis,
                                           Rectangle2D dataArea,
                                           CategoryDataset dataset,
                                           int row,
                                           int column,
                                           CategoryItemRendererState state,
                                           double previous,
                                           double current) {
    
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    
    // Calculate Y coordinates
    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);
    
    if (j2dy1 < j2dy0) {
        double temp = j2dy1;
        j2dy1 = j2dy0;
        j2dy0 = temp;
    }
    
    // Get category keys
    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    
    double rectWidth = state.getBarWidth();
    double rectHeight = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
    double rectX = 0.0;
    double rectY = 0.0;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        rectY = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey,
                dataset, getItemMargin(), dataArea, RectangleEdge.LEFT);
        rectX = j2dy0;
        rectHeight = state.getBarWidth();
        rectY = rectY - rectHeight / 2.0;
        rectWidth = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
    } else if (orientation == PlotOrientation.VERTICAL) {
        rectX = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey,
                dataset, getItemMargin(), dataArea, RectangleEdge.TOP);
        rectX = rectX - rectWidth / 2.0;
        rectY = j2dy0;
    }
    
    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    return new BarDimensions(bar, rectWidth, rectHeight);
}

private Paint determineBarPaint(CategoryDataset dataset, int column, double valueDifference) {
    Paint seriesPaint;
    int categoryCount = getColumnCount();
    
    if (column == 0) {
        seriesPaint = getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        seriesPaint = getLastBarPaint();
    } else {
        if (valueDifference < 0.0) {
            seriesPaint = getNegativeBarPaint();
        } else if (valueDifference > 0.0) {
            seriesPaint = getPositiveBarPaint();
        } else {
            seriesPaint = getLastBarPaint();
        }
    }
    
    return seriesPaint;
}

private Paint applyGradientPaintTransformation(Paint seriesPaint, Rectangle2D bar) {
    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        seriesPaint = getGradientPaintTransformer().transform(gp, bar);
    }
    return seriesPaint;
}

private void drawBar(Graphics2D g2, Rectangle2D bar, Paint seriesPaint) {
    g2.setPaint(seriesPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, 
                           int row, int column, Rectangle2D bar) {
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

private void drawBarLabels(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot,
                          int row, int column, Rectangle2D bar, double valueDifference) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (valueDifference < 0.0));
    }
}

private void addBarEntity(CategoryItemRendererState state, CategoryDataset dataset,
                         int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper class to hold bar dimension data
private static class BarDimensions {
    final Rectangle2D bar;
    final double width;
    final double height;
    
    BarDimensions(Rectangle2D bar, double width, double height) {
        this.bar = bar;
        this.width = width;
        this.height = height;
    }
}