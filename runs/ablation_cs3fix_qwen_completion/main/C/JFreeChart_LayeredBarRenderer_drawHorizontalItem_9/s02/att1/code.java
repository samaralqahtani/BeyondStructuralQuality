protected void drawHorizontalItem(Graphics2D g2,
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

    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    // Calculate clipped values
    ClippedValues clipped = calculateClippedValues(value, base, lclip, uclip);
    if (clipped.barNotVisible) {
        return;
    }
    value = clipped.value;
    base = clipped.base;

    // Calculate rectangle dimensions
    RectangleDimensions rectDims = calculateRectangleDimensions(rangeAxis, dataArea, plot, domainAxis, state, base, value, row, column);
    
    // Calculate bar dimensions
    BarDimensions barDims = calculateBarDimensions(state, row, rectDims.rectY, rectDims.rectHeight);

    Rectangle2D bar = new Rectangle2D.Double(rectDims.rectX, barDims.finalY, rectDims.rectWidth, barDims.finalHeight);

    // Draw the bar
    drawBar(g2, bar, row, column);

    // Draw the outline
    drawBarOutline(g2, state, bar, row, column);

    // Draw item label
    drawItemLabelIfVisible(g2, dataset, plot, row, column, bar, rectDims.transX1, rectDims.transX2);

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private ClippedValues calculateClippedValues(double value, double base, double lclip, double uclip) {
    ClippedValues result = new ClippedValues();
    result.barNotVisible = false;
    result.value = value;
    result.base = base;

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            result.barNotVisible = true;
            return result;
        }
        result.base = uclip;
        if (value <= lclip) {
            result.value = lclip;
        }
    }
    else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            result.value = uclip;
        }
        else {
            if (value <= lclip) {
                result.value = lclip;
            }
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            result.barNotVisible = true;
            return result;
        }
        result.base = lclip;
        if (value >= uclip) {
            result.value = uclip;
        }
    }
    
    return result;
}

private RectangleDimensions calculateRectangleDimensions(ValueAxis rangeAxis,
                                                         Rectangle2D dataArea,
                                                         CategoryPlot plot,
                                                         CategoryAxis domainAxis,
                                                         CategoryItemRendererState state,
                                                         double base,
                                                         double value,
                                                         int row,
                                                         int column) {
    RectangleDimensions dims = new RectangleDimensions();
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    dims.transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    dims.transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    dims.rectX = Math.min(dims.transX1, dims.transX2);
    dims.rectWidth = Math.abs(dims.transX2 - dims.transX1);

    dims.rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
    dims.rectHeight = state.getBarWidth();
    
    return dims;
}

private BarDimensions calculateBarDimensions(CategoryItemRendererState state, int row, double rectY, double rectHeight) {
    BarDimensions dims = new BarDimensions();
    
    int seriesCount = getRowCount();
    double shift = 0.0;
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    double adjustedRectHeight = widthFactor * rectHeight;
    double adjustedRectY = rectY + (1 - widthFactor) * rectHeight / 2.0;
    if (seriesCount > 1) {
        shift = adjustedRectHeight * 0.20 / (seriesCount - 1);
    }

    dims.finalY = adjustedRectY + ((seriesCount - 1 - row) * shift);
    dims.finalHeight = adjustedRectHeight - (seriesCount - 1 - row) * shift * 2;
    
    return dims;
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot, 
                                   int row, int column, Rectangle2D bar, double transX1, double transX2) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntityInformation(CategoryItemRendererState state, CategoryDataset dataset, 
                                     int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper classes for returning multiple values
private static class ClippedValues {
    boolean barNotVisible;
    double value;
    double base;
}

private static class RectangleDimensions {
    double transX1;
    double transX2;
    double rectX;
    double rectWidth;
    double rectY;
    double rectHeight;
}

private static class BarDimensions {
    double finalY;
    double finalHeight;
}