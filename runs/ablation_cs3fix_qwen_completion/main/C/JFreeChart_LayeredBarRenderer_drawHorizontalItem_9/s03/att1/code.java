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
    
    // Handle clipping based on value ranges
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return; // bar is not visible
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
        else if (value <= lclip) {
            value = lclip;
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return; // bar is not visible
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }

    // Calculate rectangle coordinates
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);

    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    // Calculate bar dimensions
    BarDimensionCalculation dimCalc = calculateBarDimensions(row, state);
    double adjustedRectY = rectY + dimCalc.yOffset;
    double adjustedRectHeight = dimCalc.height;

    Rectangle2D bar = new Rectangle2D.Double(rectX, adjustedRectY, rectWidth, adjustedRectHeight);

    // Draw the bar
    drawBar(g2, bar, row, column);

    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);

    // Handle labels
    drawBarLabel(g2, dataset, plot, row, column, bar, transX1 > transX2);

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private BarDimensionCalculation calculateBarDimensions(int row, CategoryItemRendererState state) {
    int seriesCount = getRowCount();
    double widthFactor = calculateWidthFactor(row);
    double rectHeight = widthFactor * state.getBarWidth();
    double yOffset = (1 - widthFactor) * state.getBarWidth() / 2.0;
    
    if (seriesCount > 1) {
        double shift = rectHeight * 0.20 / (seriesCount - 1);
        yOffset += (seriesCount - 1 - row) * shift;
        rectHeight -= (seriesCount - 1 - row) * shift * 2;
    }
    
    return new BarDimensionCalculation(rectHeight, yOffset);
}

private double calculateWidthFactor(int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor;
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

private void drawBarLabel(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot,
                         int row, int column, Rectangle2D bar, boolean inverted) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, inverted);
    }
}

private void collectEntityInformation(CategoryItemRendererState state, 
                                     CategoryDataset dataset, 
                                     int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarDimensionCalculation {
    final double height;
    final double yOffset;
    
    BarDimensionCalculation(double height, double yOffset) {
        this.height = height;
        this.yOffset = yOffset;
    }
}