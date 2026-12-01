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

    // Get chart dimensions and orientation
    int categoryCount = getColumnCount();
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    // Calculate bar coordinates and dimensions
    BarCoordinates barCoords = calculateBarCoordinates(rangeAxis, dataArea, 
        rangeAxisLocation, previous, current, state, domainAxis, 
        dataset, row, column, orientation);

    // Create bar rectangle
    Rectangle2D bar = new Rectangle2D.Double(barCoords.x, barCoords.y, 
        barCoords.width, barCoords.height);

    // Determine bar color
    Paint seriesPaint = determineBarPaint(column, categoryCount, 
        current - previous, bar);

    // Apply gradient transformation if needed
    seriesPaint = applyGradientTransform(seriesPaint, bar);

    // Draw the bar
    g2.setPaint(seriesPaint);
    g2.fill(bar);

    // Draw bar outline
    drawBarOutline(g2, state, row, column, bar);

    // Draw item labels
    drawItemLabels(g2, dataset, row, column, plot, bar, current - previous);

    // Add entity collection
    addEntityCollection(state, dataset, row, column, bar);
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

private BarCoordinates calculateBarCoordinates(ValueAxis rangeAxis, 
                                               Rectangle2D dataArea,
                                               RectangleEdge rangeAxisLocation,
                                               double previous, 
                                               double current,
                                               CategoryItemRendererState state,
                                               CategoryAxis domainAxis,
                                               CategoryDataset dataset,
                                               int row, 
                                               int column,
                                               PlotOrientation orientation) {
    
    // Calculate Y coordinates
    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);
    
    if (j2dy1 < j2dy0) {
        double temp = j2dy1;
        j2dy1 = j2dy0;
        j2dy0 = temp;
    }

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
    
    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    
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
    
    return new BarCoordinates(rectX, rectY, rectWidth, rectHeight);
}

private Paint determineBarPaint(int column, int categoryCount, 
                                double valDiff, Rectangle2D bar) {
    Paint seriesPaint;
    
    if (column == 0) {
        seriesPaint = getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        seriesPaint = getLastBarPaint();
    } else {
        if (valDiff < 0.0) {
            seriesPaint = getNegativeBarPaint();
        } else if (valDiff > 0.0) {
            seriesPaint = getPositiveBarPaint();
        } else {
            seriesPaint = getLastBarPaint();
        }
    }
    
    return seriesPaint;
}

private Paint applyGradientTransform(Paint seriesPaint, Rectangle2D bar) {
    if (getGradientPaintTransformer() != null 
            && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        return getGradientPaintTransformer().transform(gp, bar);
    }
    return seriesPaint;
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, 
                            int row, int column, Rectangle2D bar) {
    if (isDrawBarOutline() 
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, 
                            int row, int column, CategoryPlot plot, 
                            Rectangle2D bar, double valDiff) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, 
                (valDiff < 0.0));
    }
}

private void addEntityCollection(CategoryItemRendererState state, 
                                 CategoryDataset dataset, 
                                 int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper class to encapsulate bar coordinates
private static class BarCoordinates {
    final double x, y, width, height;
    
    BarCoordinates(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }
}