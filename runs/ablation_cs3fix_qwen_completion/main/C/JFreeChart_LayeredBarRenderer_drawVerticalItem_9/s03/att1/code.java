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
    
    // Calculate bar Y coordinates
    double[] yCoords = calculateBarYCoordinates(value, rangeAxis, dataArea, plot);
    double rectY = yCoords[0];
    double rectHeight = yCoords[1];

    // Calculate bar width and positioning
    double[] widthInfo = calculateBarWidthInfo(row, state);
    double rectWidth = widthInfo[0];
    rectX = rectX + widthInfo[1];

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    
    // Draw the bar
    drawBar(g2, bar, row, column);
    
    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);
    
    // Draw item labels
    drawItemLabels(g2, rangeAxis, dataArea, plot, dataset, row, column, bar, value);
    
    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private double calculateRectX(CategoryAxis domainAxis, int column, 
                             Rectangle2D dataArea, CategoryPlot plot, 
                             CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateBarYCoordinates(double value, ValueAxis rangeAxis, 
                                          Rectangle2D dataArea, CategoryPlot plot) {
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
    double rectHeight = Math.abs(transY2 - transY1);
    
    return new double[] { rectY, rectHeight };
}

private double[] calculateBarWidthInfo(int row, CategoryItemRendererState state) {
    int seriesCount = getRowCount();
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    double rectWidth = widthFactor * state.getBarWidth();
    double shift = 0.0;
    if (seriesCount > 1) {
        // needs to be improved !!!
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }
    double xShift = (seriesCount - 1 - row) * shift;
    double adjustedWidth = rectWidth - (seriesCount - 1 - row) * shift * 2;
    
    return new double[] { adjustedWidth, xShift };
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

private void drawItemLabels(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea,
                           CategoryPlot plot, CategoryDataset dataset,
                           int row, int column, Rectangle2D bar, double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    if (uclip <= 0.0) {
        base = uclip;
    } else if (lclip <= 0.0) {
        // base remains 0.0
    } else {
        base = getLowerClip();
    }
    
    RectangleEdge edge = plot.getRangeAxisEdge();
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