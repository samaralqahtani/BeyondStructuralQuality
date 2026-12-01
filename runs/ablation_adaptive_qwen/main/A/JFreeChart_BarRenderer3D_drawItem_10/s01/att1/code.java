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

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Rectangle2D adjusted = createAdjustedRectangle(dataArea);
    
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis, state, row, column);
    
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    BarCoordinates barCoords = calculateBarCoordinates(plot, rangeAxis, adjusted, barL0L1, barW0, orientation, state);
    Paint itemPaint = getItemPaint(row, column);
    
    drawBar(g2, barCoords.bar, itemPaint);
    draw3DEffects(g2, barCoords, itemPaint);
    drawBarOutline(g2, barCoords, state, row, column);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, value, barCoords.bar);
    addItemEntityIfCollecting(state, dataset, row, column, barCoords);
}

private Rectangle2D createAdjustedRectangle(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
        dataArea.getX(),
        dataArea.getY() + getYOffset(),
        dataArea.getWidth() - getXOffset(),
        dataArea.getHeight() - getYOffset()
    );
}

private BarCoordinates calculateBarCoordinates(CategoryPlot plot, ValueAxis rangeAxis, 
                                              Rectangle2D adjusted, double[] barL0L1, 
                                              double barW0, PlotOrientation orientation, 
                                              CategoryItemRendererState state) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);

    Rectangle2D bar;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        bar = new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }

    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath bar3dRight = null;
    if (barLength > 0.0) {
        bar3dRight = new GeneralPath();
        bar3dRight.moveTo((float) x2, (float) y3);
        bar3dRight.lineTo((float) x2, (float) y1);
        bar3dRight.lineTo((float) x3, (float) y0);
        bar3dRight.lineTo((float) x3, (float) y2);
        bar3dRight.closePath();
    }

    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();

    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) x0, (float) y3);
    barOutline.lineTo((float) x0, (float) y1);
    barOutline.lineTo((float) x1, (float) y0);
    barOutline.lineTo((float) x3, (float) y0);
    barOutline.lineTo((float) x3, (float) y2);
    barOutline.lineTo((float) x2, (float) y3);
    barOutline.closePath();

    return new BarCoordinates(bar, bar3dRight, bar3dTop, barOutline);
}

private void drawBar(Graphics2D g2, Rectangle2D bar, Paint itemPaint) {
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void draw3DEffects(Graphics2D g2, BarCoordinates barCoords, Paint itemPaint) {
    if (barCoords.bar3dRight != null) {
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(barCoords.bar3dRight);
    }
    g2.fill(barCoords.bar3dTop);
}

private void drawBarOutline(Graphics2D g2, BarCoordinates barCoords, 
                           CategoryItemRendererState state, int row, int column) {
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(barCoords.bar);
        
        if (barCoords.bar3dRight != null) {
            g2.draw(barCoords.bar3dRight);
        }
        g2.draw(barCoords.bar3dTop);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column,
                                   CategoryPlot plot, double value, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntityIfCollecting(CategoryItemRendererState state, CategoryDataset dataset, 
                                       int row, int column, BarCoordinates barCoords) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, barCoords.barOutline);
    }
}

private static class BarCoordinates {
    final Rectangle2D bar;
    final GeneralPath bar3dRight;
    final GeneralPath bar3dTop;
    final GeneralPath barOutline;

    BarCoordinates(Rectangle2D bar, GeneralPath bar3dRight, GeneralPath bar3dTop, GeneralPath barOutline) {
        this.bar = bar;
        this.bar3dRight = bar3dRight;
        this.bar3dTop = bar3dTop;
        this.barOutline = barOutline;
    }
}