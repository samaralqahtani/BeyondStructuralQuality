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

    // Get plot orientation and axis location
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    // Calculate bar coordinates and dimensions
    BarCoordinates barCoords = calculateBarCoordinates(
        rangeAxis, dataArea, rangeAxisLocation, previous, current, 
        state, domainAxis, dataset, row, column, orientation);

    // Create bar rectangle
    Rectangle2D bar = new Rectangle2D.Double(
        barCoords.rectX, barCoords.rectY, 
        barCoords.rectWidth, barCoords.rectHeight);

    // Determine bar paint
    Paint seriesPaint = determineBarPaint(dataset, column, current - previous);
    seriesPaint = transformGradientPaint(seriesPaint, bar);

    // Draw the bar
    g2.setPaint(seriesPaint);
    g2.fill(bar);

    // Draw outline if needed
    drawBarOutline(g2, state, row, column, bar);

    // Draw item label
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, current - previous);

    // Add entity if collecting
    addEntityIfCollecting(state, dataset, row, column, bar);
}

private double calculatePreviousValue(CategoryItemRendererState state, 
                                     CategoryDataset dataset, 
                                     int column) {
    if (column == dataset.getColumnCount() - 1) {
        return 0.0;
    }
    return state.getSeriesRunningTotal();
}

private double calculateCurrentValue(double previous, 
                                   CategoryDataset dataset, 
                                   int row, 
                                   int column) {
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
    
    double rectX = 0.0;
    double rectY = 0.0;

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    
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

private Paint determineBarPaint(CategoryDataset dataset, int column, double valDiff) {
    int categoryCount = getColumnCount();
    
    if (column == 0) {
        return getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        return getLastBarPaint();
    } else {
        if (valDiff < 0.0) {
            return getNegativeBarPaint();
        } else if (valDiff > 0.0) {
            return getPositiveBarPaint();
        } else {
            return getLastBarPaint();
        }
    }
}

private Paint transformGradientPaint(Paint seriesPaint, Rectangle2D bar) {
    if (getGradientPaintTransformer() != null 
            && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        return getGradientPaintTransformer().transform(gp, bar);
    }
    return seriesPaint;
}

private void drawBarOutline(Graphics2D g2, 
                           CategoryItemRendererState state, 
                           int row, 
                           int column, 
                           Rectangle2D bar) {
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

private void drawItemLabelIfVisible(Graphics2D g2,
                                   CategoryDataset dataset,
                                   int row,
                                   int column,
                                   CategoryPlot plot,
                                   Rectangle2D bar,
                                   double valDiff) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (valDiff < 0.0));
    }
}

private void addEntityIfCollecting(CategoryItemRendererState state,
                                  CategoryDataset dataset,
                                  int row,
                                  int column,
                                  Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper class to hold bar coordinate information
private static class BarCoordinates {
    final double rectX;
    final double rectY;
    final double rectWidth;
    final double rectHeight;
    
    public BarCoordinates(double rectX, double rectY, double rectWidth, double rectHeight) {
        this.rectX = rectX;
        this.rectY = rectY;
        this.rectWidth = rectWidth;
        this.rectHeight = rectHeight;
    }
}