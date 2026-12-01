protected void drawVerticalItem(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                CategoryDataset dataset,
                                int row,
                                int column) {

    // nothing is drawn for null values...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    // Calculate bar position and dimensions
    BarDimensions barDim = calculateBarDimensions(domainAxis, dataArea, plot, 
        dataset, row, column, state, dataValue);
    
    if (barDim == null) {
        return; // bar is not visible
    }

    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(barDim, row, state);

    // Draw the bar
    drawBar(g2, bar, row, column);

    // Draw the outline
    drawBarOutline(g2, bar, state, row, column);

    // Draw item labels
    drawBarLabels(g2, dataArea, plot, rangeAxis, dataset, row, column, bar, barDim.base, barDim.value);

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private BarDimensions calculateBarDimensions(CategoryAxis domainAxis,
                                           Rectangle2D dataArea,
                                           CategoryPlot plot,
                                           CategoryDataset dataset,
                                           int row,
                                           int column,
                                           CategoryItemRendererState state,
                                           Number dataValue) {
    
    // BAR X calculation
    double rectX = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    // BAR Y calculation
    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return null; // bar is not visible
        }
        base = uclip;
        if (value <= lclip) {
            value = lclip;
        }
    }
    else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            value = uclip;
        }
        else {
            if (value <= lclip) {
                value = lclip;
            }
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return null; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    // Apply width factor
    double widthFactor = getWidthFactor(row);
    rectWidth = widthFactor * state.getBarWidth();
    rectX = rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;

    return new BarDimensions(rectX, rectY, rectWidth, rectHeight, base, value);
}

private double getWidthFactor(int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor;
}

private Rectangle2D createBarRectangle(BarDimensions barDim, int row, CategoryItemRendererState state) {
    int seriesCount = getRowCount();
    double shift = 0.0;
    
    if (seriesCount > 1) {
        // needs to be improved !!!
        shift = barDim.rectWidth * 0.20 / (seriesCount - 1);
    }

    double adjustedX = barDim.rectX + ((seriesCount - 1 - row) * shift);
    double adjustedWidth = barDim.rectWidth - (seriesCount - 1 - row) * shift * 2;
    
    return new Rectangle2D.Double(adjustedX, barDim.rectY, adjustedWidth, barDim.rectHeight);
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, CategoryItemRendererState state, int row, int column) {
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

private void drawBarLabels(Graphics2D g2, Rectangle2D dataArea, CategoryPlot plot, 
                          ValueAxis rangeAxis, CategoryDataset dataset, 
                          int row, int column, Rectangle2D bar, double base, double value) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        RectangleEdge edge = plot.getRangeAxisEdge();
        double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntityInformation(CategoryItemRendererState state, 
                                     CategoryDataset dataset, int row, int column, 
                                     Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper class to hold bar dimension data
private static class BarDimensions {
    final double rectX;
    final double rectY;
    final double rectWidth;
    final double rectHeight;
    final double base;
    final double value;
    
    BarDimensions(double rectX, double rectY, double rectWidth, double rectHeight, 
                  double base, double value) {
        this.rectX = rectX;
        this.rectY = rectY;
        this.rectWidth = rectWidth;
        this.rectHeight = rectHeight;
        this.base = base;
        this.value = value;
    }
}