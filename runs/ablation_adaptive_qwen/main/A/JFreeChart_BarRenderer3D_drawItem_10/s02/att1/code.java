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

    // check the value we are plotting...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Rectangle2D adjusted = createAdjustedRectangle(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis,
            state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;  // the bar is not visible
    }

    Rectangle2D bar = calculateBarRectangle(orientation, rangeAxis, adjusted, 
            plot, state, barW0, barL0L1);
    
    Paint itemPaint = getItemPaint(row, column);
    drawBarAndShadows(g2, bar, itemPaint, orientation);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutlines(g2, bar, itemPaint, row, column);
    }

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }

    // add an item entity, if this information is being collected
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath barOutline = createBarOutlinePath(bar);
        addItemEntity(entities, dataset, row, column, barOutline);
    }
}

private Rectangle2D createAdjustedRectangle(Rectangle2D dataArea) {
    return new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D calculateBarRectangle(PlotOrientation orientation, 
                                        ValueAxis rangeAxis, 
                                        Rectangle2D adjusted,
                                        CategoryPlot plot,
                                        CategoryItemRendererState state,
                                        double barW0,
                                        double[] barL0L1) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength,
                state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(),
                barLength);
    }
}

private void drawBarAndShadows(Graphics2D g2, Rectangle2D bar, Paint itemPaint, 
                              PlotOrientation orientation) {
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // Calculate 3D effect coordinates
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();
    double barLength = bar instanceof Rectangle2D.Horizontal ? 
            bar.getWidth() : bar.getHeight();

    // Draw right shadow
    if (barLength > 0.0) {
        GeneralPath bar3dRight = new GeneralPath();
        bar3dRight.moveTo((float) x2, (float) y3);
        bar3dRight.lineTo((float) x2, (float) y1);
        bar3dRight.lineTo((float) x3, (float) y0);
        bar3dRight.lineTo((float) x3, (float) y2);
        bar3dRight.closePath();

        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(bar3dRight);
    }

    // Draw top shadow
    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();
    g2.fill(bar3dTop);
}

private void drawBarOutlines(Graphics2D g2, Rectangle2D bar, Paint itemPaint, 
                            int row, int column) {
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
    
    // Calculate and draw 3D outlines
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();
    double barLength = bar instanceof Rectangle2D.Horizontal ? 
            bar.getWidth() : bar.getHeight();

    if (barLength > 0.0) {
        GeneralPath bar3dRight = new GeneralPath();
        bar3dRight.moveTo((float) x2, (float) y3);
        bar3dRight.lineTo((float) x2, (float) y1);
        bar3dRight.lineTo((float) x3, (float) y0);
        bar3dRight.lineTo((float) x3, (float) y2);
        bar3dRight.closePath();
        g2.draw(bar3dRight);
    }

    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();
    g2.draw(bar3dTop);
}

private GeneralPath createBarOutlinePath(Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) x0, (float) y3);
    barOutline.lineTo((float) x0, (float) y1);
    barOutline.lineTo((float) x1, (float) y0);
    barOutline.lineTo((float) x3, (float) y0);
    barOutline.lineTo((float) x3, (float) y2);
    barOutline.lineTo((float) x2, (float) y3);
    barOutline.closePath();
    return barOutline;
}