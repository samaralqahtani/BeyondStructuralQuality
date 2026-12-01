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
    Rectangle2D adjusted = calculateAdjustedArea(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis, state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);

    Rectangle2D bar = createBar(orientation, barW0, barL0, barLength, state.getBarWidth());
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    GeneralPath bar3dRight = createBar3dRight(bar, itemPaint, barLength);
    GeneralPath bar3dTop = createBar3dTop(bar);
    g2.fill(bar3dTop);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, row, column, bar, bar3dRight, bar3dTop);
    }

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, createBarOutline(bar));
    }
}

private Rectangle2D calculateAdjustedArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D createBar(PlotOrientation orientation, double barW0, double barL0, double barLength, double barWidth) {
    return orientation == PlotOrientation.HORIZONTAL
            ? new Rectangle2D.Double(barL0, barW0, barLength, barWidth)
            : new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
}

private GeneralPath createBar3dRight(Rectangle2D bar, Paint itemPaint, double barLength) {
    if (barLength <= 0.0) {
        return null;
    }

    GeneralPath bar3dRight = new GeneralPath();
    bar3dRight.moveTo((float) bar.getMaxX(), (float) bar.getMaxY());
    bar3dRight.lineTo((float) bar.getMaxX(), (float) bar.getMinY());
    bar3dRight.lineTo((float) bar.getMaxX() + (float) getXOffset(), (float) bar.getMinY() - (float) getYOffset());
    bar3dRight.lineTo((float) bar.getMaxX() + (float) getXOffset(), (float) bar.getMaxY() - (float) getYOffset());
    bar3dRight.closePath();

    if (itemPaint instanceof Color) {
        g2.setPaint(((Color) itemPaint).darker());
    }
    g2.fill(bar3dRight);

    return bar3dRight;
}

private GeneralPath createBar3dTop(Rectangle2D bar) {
    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) bar.getMinX(), (float) bar.getMinY());
    bar3dTop.lineTo((float) bar.getMinX() + (float) getXOffset(), (float) bar.getMinY() - (float) getYOffset());
    bar3dTop.lineTo((float) bar.getMaxX() + (float) getXOffset(), (float) bar.getMinY() - (float) getYOffset());
    bar3dTop.lineTo((float) bar.getMaxX(), (float) bar.getMinY());
    bar3dTop.closePath();

    return bar3dTop;
}

private void drawBarOutline(Graphics2D g2, int row, int column, Rectangle2D bar, GeneralPath bar3dRight, GeneralPath bar3dTop) {
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
    if (bar3dRight != null) {
        g2.draw(bar3dRight);
    }
    if (bar3dTop != null) {
        g2.draw(bar3dTop);
    }
}

private GeneralPath createBarOutline(Rectangle2D bar) {
    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) bar.getMinX(), (float) bar.getMaxY());
    barOutline.lineTo((float) bar.getMinX(), (float) bar.getMinY());
    barOutline.lineTo((float) bar.getMinX() + (float) getXOffset(), (float) bar.getMinY() - (float) getYOffset());
    barOutline.lineTo((float) bar.getMaxX() + (float) getXOffset(), (float) bar.getMinY() - (float) getYOffset());
    barOutline.lineTo((float) bar.getMaxX() + (float) getXOffset(), (float) bar.getMaxY() - (float) getYOffset());
    barOutline.lineTo((float) bar.getMaxX(), (float) bar.getMaxY());
    barOutline.closePath();

    return barOutline;
}