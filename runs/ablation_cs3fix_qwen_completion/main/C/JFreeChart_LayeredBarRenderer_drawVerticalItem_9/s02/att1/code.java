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
    double rectX = calculateRectX(domainAxis, column, dataArea, state);
    double value = dataValue.doubleValue();
    
    // Handle clipping
    double[] clippedValues = calculateClippedValues(value);
    double base = clippedValues[0];
    value = clippedValues[1];
    
    // Calculate bar coordinates
    double[] barCoords = calculateBarCoordinates(rangeAxis, dataArea, plot, base, value);
    double rectY = barCoords[0];
    double rectHeight = barCoords[1];
    
    // Calculate bar width and shift
    int seriesCount = getRowCount();
    double[] widthAndShift = calculateWidthAndShift(state, row, seriesCount);
    double rectWidth = widthAndShift[0];
    double shift = widthAndShift[1];
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(rectX, rectY, rectWidth, rectHeight, shift, row, seriesCount);
    
    // Draw the bar
    drawBar(g2, bar, row, column);
    
    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);
    
    // Draw item labels
    drawItemLabels(g2, rangeAxis, dataArea, plot, bar, base, value, row, column, dataset);
    
    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private double calculateRectX(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateClippedValues(double value) {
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
    
    return new double[]{base, value};
}

private double[] calculateBarCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double base, double value) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);
    
    return new double[]{rectY, rectHeight};
}

private double[] calculateWidthAndShift(CategoryItemRendererState state, int row, int seriesCount) {
    double shift = 0.0;
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    double rectWidth = widthFactor * state.getBarWidth();
    
    if (seriesCount > 1) {
        // needs to be improved !!!
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }
    
    return new double[]{rectWidth, shift};
}

private Rectangle2D createBarRectangle(double rectX, double rectY, double rectWidth, double rectHeight, double shift, int row, int seriesCount) {
    return new Rectangle2D.Double(
        (rectX + ((seriesCount - 1 - row) * shift)), rectY,
        (rectWidth - (seriesCount - 1 - row) * shift * 2), rectHeight);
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

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, Rectangle2D bar, int row, int column) {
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

private void drawItemLabels(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Rectangle2D bar, 
                           double base, double value, int row, int column, CategoryDataset dataset) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (transX1 > transX2));
    }
}

private void collectEntities(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}