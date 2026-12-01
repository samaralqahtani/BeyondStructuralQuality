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

    Rectangle2D bar = createBar(orientation, barL0, barW0, barLength, state.getBarWidth());
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarComponents(g2, bar, itemPaint, row, column, barLength);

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

private Rectangle2D createBar(PlotOrientation orientation, double barL0, double barW0, double barLength, double barWidth) {
    return orientation == PlotOrientation.HORIZONTAL
            ? new Rectangle2D.Double(barL0, barW0, barLength, barWidth)
            : new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
}

private void drawBarComponents(Graphics2D g2, Rectangle2D bar, Paint itemPaint, int row, int column, double barLength) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath bar3dRight = createBar3dRight(barLength, x2, y3, y1, x3, y0, y2);
    if (bar3dRight != null) {
        g2.setPaint(((Color) itemPaint).darker());
        g2.fill(bar3dRight);
    }

    GeneralPath bar3dTop = createBar3dTop(x0, y1, x1, y0, x3, x2);
    g2.fill(bar3dTop);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, bar3dRight, bar3dTop, row, column);
    }
}

private GeneralPath createBar3dRight(double barLength, double x2, double y3, double y1, double x3, double y0, double y2) {
    if (barLength <= 0.0) {
        return null;
    }

    GeneralPath bar3dRight = new GeneralPath();
    bar3dRight.moveTo((float) x2, (float) y3);
    bar3dRight.lineTo((float) x2, (float) y1);
    bar3dRight.lineTo((float) x3, (float) y0);
    bar3dRight.lineTo((float) x3, (float) y2);
    bar3dRight.closePath();

    return bar3dRight;
}

private GeneralPath createBar3dTop(double x0, double y1, double x1, double y0, double x3, double x2) {
    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();

    return bar3dTop;
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, GeneralPath bar3dRight, GeneralPath bar3dTop, int row, int column) {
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