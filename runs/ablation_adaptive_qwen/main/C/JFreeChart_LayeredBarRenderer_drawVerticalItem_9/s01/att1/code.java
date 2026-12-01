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

    // BAR X
    double rectX = calculateRectX(domainAxis, column, dataArea, plot, state);
    
    // BAR Y and height calculations
    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    // Determine visible range based on clip values
    double[] clippedRange = calculateClippedRange(value, base, lclip, uclip);
    base = clippedRange[0];
    value = clippedRange[1];

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);

    double rectHeight = Math.abs(transY2 - transY1);

    // Calculate bar dimensions
    int seriesCount = getRowCount();
    double[] barDimensions = calculateBarDimensions(state, row, seriesCount, rectX);
    double rectWidth = barDimensions[0];
    rectX = barDimensions[1];

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    
    // Draw the bar
    drawBar(g2, bar, row, column);

    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);

    // Draw item labels
    drawItemLabels(g2, rangeAxis, base, value, dataArea, edge, dataset, row, column, plot, bar);

    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private double calculateRectX(CategoryAxis domainAxis, int column, Rectangle2D dataArea, 
                              CategoryPlot plot, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateClippedRange(double value, double base, double lclip, double uclip) {
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return new double[]{base, value}; // bar is not visible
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
            return new double[]{base, value}; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }
    return new double[]{base, value};
}

private double[] calculateBarDimensions(CategoryItemRendererState state, int row, 
                                       int seriesCount, double rectX) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    double rectWidth = widthFactor * state.getBarWidth();
    rectX = rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;
    
    if (seriesCount > 1) {
        double shift = rectWidth * 0.20 / (seriesCount - 1);
        rectX = rectX + ((seriesCount - 1 - row) * shift);
        rectWidth = rectWidth - (seriesCount - 1 - row) * shift * 2;
    }
    
    return new double[]{rectWidth, rectX};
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

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, 
                           Rectangle2D bar, int row, int column) {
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

private void drawItemLabels(Graphics2D g2, ValueAxis rangeAxis, double base, double value,
                           Rectangle2D dataArea, RectangleEdge edge, CategoryDataset dataset,
                           int row, int column, CategoryPlot plot, Rectangle2D bar) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (transX1 > transX2));
    }
}

private void collectEntities(CategoryItemRendererState state, CategoryDataset dataset,
                             int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}