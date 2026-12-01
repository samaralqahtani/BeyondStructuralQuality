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

    double rectX = calculateRectX(domainAxis, column, dataArea, plot, state);
    double value = dataValue.doubleValue();
    
    // Calculate clipped value and base
    double[] clippedResult = calculateClippedValueAndBase(value);
    if (clippedResult == null) {
        return; // bar is not visible
    }
    double clippedValue = clippedResult[0];
    double base = clippedResult[1];

    // Calculate rectangle dimensions
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(clippedValue, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    // Calculate bar rectangle
    Rectangle2D bar = calculateBarRectangle(rectX, rectY, state, row, rectHeight, plot);
    Paint itemPaint = getItemPaint(row, column);
    
    // Transform gradient paint if needed
    itemPaint = transformGradientPaintIfNecessary(itemPaint, bar);

    // Draw the bar
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // Draw outline if needed
    drawBarOutlineIfNeeded(g2, state, row, column, bar);

    // Draw item labels
    drawItemLabelsIfVisible(g2, dataset, plot, rangeAxis, edge, 
                             base, clippedValue, row, column, bar, dataArea);

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private double calculateRectX(CategoryAxis domainAxis, int column, 
                              Rectangle2D dataArea, CategoryPlot plot, 
                              CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateClippedValueAndBase(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    double resultValue = value;

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return null; // bar is not visible
        }
        base = uclip;
        if (value <= lclip) {
            resultValue = lclip;
        }
    }
    else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            resultValue = uclip;
        }
        else {
            if (value <= lclip) {
                resultValue = lclip;
            }
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return null; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           resultValue = uclip;
        }
    }
    
    return new double[]{resultValue, base};
}

private Rectangle2D calculateBarRectangle(double rectX, double rectY, 
                                         CategoryItemRendererState state, 
                                         int row, double rectHeight, 
                                         CategoryPlot plot) {
    int seriesCount = plot.getDataset().getRowCount();
    double rectWidth = calculateRectWidth(state, row);
    double shift = calculateShift(seriesCount, rectWidth);
    
    double adjustedRectX = rectX + ((seriesCount - 1 - row) * shift);
    double adjustedWidth = rectWidth - (seriesCount - 1 - row) * shift * 2;
    
    return new Rectangle2D.Double(adjustedRectX, rectY, adjustedWidth, rectHeight);
}

private double calculateRectWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double calculateShift(int seriesCount, double rectWidth) {
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }
    return shift;
}

private Paint transformGradientPaintIfNecessary(Paint itemPaint, Rectangle2D bar) {
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        return t.transform((GradientPaint) itemPaint, bar);
    }
    return itemPaint;
}

private void drawBarOutlineIfNeeded(Graphics2D g2, CategoryItemRendererState state,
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

private void drawItemLabelsIfVisible(Graphics2D g2, CategoryDataset dataset,
                                     CategoryPlot plot, ValueAxis rangeAxis,
                                     RectangleEdge edge, double base, double value,
                                     int row, int column, Rectangle2D bar,
                                     Rectangle2D dataArea) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (transX1 > transX2));
    }
}

private void collectEntityInformation(CategoryItemRendererState state,
                                     CategoryDataset dataset,
                                     int row, int column,
                                     Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}