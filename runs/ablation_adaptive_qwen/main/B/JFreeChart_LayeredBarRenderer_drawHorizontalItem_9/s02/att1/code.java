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
    
    // Calculate visible range based on clipping bounds
    if (uclip <= 0.0) {  
        if (value >= uclip) {
            return; // bar is not visible
        }
        base = uclip;
        if (value <= lclip) {
            value = lclip;
        }
    }
    else if (lclip <= 0.0) { 
        if (value >= uclip) {
            value = uclip;
        }
        else if (value <= lclip) {
            value = lclip;
        }
    }
    else { 
        if (value <= lclip) {
            return; // bar is not visible
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }

    // Transform coordinates
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);
    double rectY = calculateRectY(domainAxis, dataArea, state, column);
    
    // Calculate bar dimensions
    BarDimension barDim = calculateBarDimensions(state, row);
    
    // Create and draw the bar
    Rectangle2D bar = new Rectangle2D.Double(rectX, 
            rectY + ((getRowCount() - 1 - row) * barDim.shift), 
            rectWidth, 
            barDim.height - (getRowCount() - 1 - row) * barDim.shift * 2);

    drawBar(g2, state, row, column, bar);
    
    // Handle labels
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (transX1 > transX2));
    }

    // Collect entity information
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateRectY(CategoryAxis domainAxis, Rectangle2D dataArea, 
                             CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, getPlot().getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BarDimension calculateBarDimensions(CategoryItemRendererState state, int row) {
    double shift = 0.0;
    double rectHeight = 0.0;
    double widthFactor = 1.0;
    
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    
    rectHeight = widthFactor * state.getBarWidth();
    double rectY = calculateRectY(getPlot().getDomainAxis(), 
                                state.getArea(), state, 0) + 
                   (1 - widthFactor) * state.getBarWidth() / 2.0;
                   
    int seriesCount = getRowCount();
    if (seriesCount > 1) {
        shift = rectHeight * 0.20 / (seriesCount - 1);
    }
    
    return new BarDimension(rectHeight, shift, rectY);
}

private void drawBar(Graphics2D g2, CategoryItemRendererState state, 
                    int row, int column, Rectangle2D bar) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // draw the outline...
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

private static class BarDimension {
    final double height;
    final double shift;
    final double y;
    
    BarDimension(double height, double shift, double y) {
        this.height = height;
        this.shift = shift;
        this.y = y;
    }
}