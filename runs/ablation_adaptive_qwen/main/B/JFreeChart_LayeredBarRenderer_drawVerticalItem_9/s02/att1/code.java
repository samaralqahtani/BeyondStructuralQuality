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
    double rectX = calculateBarX(domainAxis, column, dataArea, state);
    double rectWidth = calculateBarWidth(state, row);
    double shift = calculateShift(rectWidth, row);
    
    // Calculate bar Y coordinates
    double value = dataValue.doubleValue();
    double base = calculateBase(value);
    double clippedValue = clipValue(value, base);
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(clippedValue, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    // Create and draw the bar
    Rectangle2D bar = createBarRectangle(rectX, rectY, rectWidth, rectHeight, shift, row);
    drawBar(g2, bar, row, column);
    
    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);
    
    // Draw item labels
    if (shouldDrawItemLabels(row, column)) {
        drawItemLabels(g2, dataset, plot, rangeAxis, base, clippedValue, 
                      dataArea, edge, bar, row, column);
    }

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, int column, 
                           Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double calculateBarWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double calculateShift(double rectWidth, int row) {
    int seriesCount = getRowCount();
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }
    return shift;
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    if (uclip <= 0.0) {
        return uclip;
    } else if (lclip <= 0.0) {
        return 0.0;
    } else {
        return lclip;
    }
}

private double clipValue(double value, double base) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    if (uclip <= 0.0) {
        if (value <= lclip) {
            return lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            return uclip;
        } else if (value <= lclip) {
            return lclip;
        }
    } else {
        if (value >= uclip) {
            return uclip;
        }
    }
    return value;
}

private Rectangle2D createBarRectangle(double rectX, double rectY, 
                                      double rectWidth, double rectHeight, 
                                      double shift, int row) {
    int seriesCount = getRowCount();
    double adjustedRectX = rectX + (1 - (rectWidth / (calculateBarWidth(null, row)))) * 
                          calculateBarWidth(null, row) / 2.0;
    double x = adjustedRectX + ((seriesCount - 1 - row) * shift);
    double width = rectWidth - (seriesCount - 1 - row) * shift * 2;
    
    return new Rectangle2D.Double(x, rectY, width, rectHeight);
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

private boolean shouldDrawItemLabels(int row, int column) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    return generator != null && isItemLabelVisible(row, column);
}

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot,
                          ValueAxis rangeAxis, double base, double value,
                          Rectangle2D dataArea, RectangleEdge edge, 
                          Rectangle2D bar, int row, int column) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                  (transX1 > transX2));
}

private void collectEntityInformation(CategoryItemRendererState state, 
                                    CategoryDataset dataset, 
                                    int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}