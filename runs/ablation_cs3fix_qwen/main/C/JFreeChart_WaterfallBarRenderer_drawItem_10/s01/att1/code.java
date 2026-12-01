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

    double previous = calculatePreviousValue(state, dataset, column);
    double current = calculateCurrentValue(dataset, row, column, previous);
    state.setSeriesRunningTotal(current);

    int categoryCount = getColumnCount();
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    // Calculate coordinates
    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);
    
    // Ensure correct order
    if (j2dy1 < j2dy0) {
        double temp = j2dy1;
        j2dy1 = j2dy0;
        j2dy0 = temp;
    }

    double valDiff = current - previous;
    
    // Create rectangle based on orientation
    Rectangle2D bar = createBarRectangle(dataArea, plot, domainAxis, dataset, 
                                         row, column, j2dy0, j2dy1, state, orientation);

    // Determine paint color
    Paint seriesPaint = determineBarPaint(column, categoryCount, valDiff);
    
    // Apply gradient transformation if needed
    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        seriesPaint = getGradientPaintTransformer().transform(gp, bar);
    }
    
    // Draw the bar
    g2.setPaint(seriesPaint);
    g2.fill(bar);

    // Draw outline if required
    drawBarOutline(g2, state, row, column, bar);

    // Draw label if required
    drawBarLabel(g2, dataset, row, column, plot, bar, valDiff);

    // Add entity if collecting information
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculatePreviousValue(CategoryItemRendererState state, 
                                     CategoryDataset dataset, 
                                     int column) {
    if (column == dataset.getColumnCount() - 1) {
        return 0.0;
    }
    return state.getSeriesRunningTotal();
}

private double calculateCurrentValue(CategoryDataset dataset, 
                                   int row, 
                                   int column, 
                                   double previous) {
    double current = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        current = previous + n.doubleValue();
    }
    return current;
}

private Rectangle2D createBarRectangle(Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      CategoryDataset dataset,
                                      int row,
                                      int column,
                                      double j2dy0,
                                      double j2dy1,
                                      CategoryItemRendererState state,
                                      PlotOrientation orientation) {
    double rectX = 0.0;
    double rectY = 0.0;
    double rectWidth = state.getBarWidth();
    double rectHeight = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));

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
    
    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private Paint determineBarPaint(int column, int categoryCount, double valDiff) {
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

private void drawBarOutline(Graphics2D g2, 
                           CategoryItemRendererState state, 
                           int row, 
                           int column, 
                           Rectangle2D bar) {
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

private void drawBarLabel(Graphics2D g2,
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