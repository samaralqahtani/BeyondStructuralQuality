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
    Rectangle2D adjusted = adjustDataArea(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis, state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    double barL0 = calculateBarL0(barL0L1, rangeAxis, adjusted, plot);
    double barLength = calculateBarLength(barL0L1, rangeAxis, adjusted, plot);

    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, state.getBarWidth(), barLength);
    drawBar(g2, bar, row, column);

    GeneralPath bar3dRight = createBar3DRight(bar, barLength);
    GeneralPath bar3dTop = createBar3DTop(bar);

    if (bar3dRight != null) {
        drawBar3DRight(g2, bar3dRight, row, column);
    }
    drawBar3DTop(g2, bar3dTop, row, column);

    if (shouldDrawBarOutline(state)) {
        drawBarOutline(g2, bar, bar3dRight, bar3dTop, row, column);
    }

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);

    addEntityIfRequired(state, dataset, row, column, bar);
}

private Rectangle2D adjustDataArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
        dataArea.getX(),
        dataArea.getY() + getYOffset(),
        dataArea.getWidth() - getXOffset(),
        dataArea.getHeight() - getYOffset()
    );
}

private double calculateBarL0(double[] barL0L1, ValueAxis rangeAxis, Rectangle2D adjusted, CategoryPlot plot) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return Math.min(transL0, transL1);
}

private double calculateBarLength(double[] barL0L1, ValueAxis rangeAxis, Rectangle2D adjusted, CategoryPlot plot) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return Math.abs(transL1 - transL0);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, double barL0, double barWidth, double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private GeneralPath createBar3DRight(Rectangle2D bar, double barLength) {
    if (barLength <= 0.0) {
        return null;
    }
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath bar3dRight = new GeneralPath();
    bar3dRight.moveTo((float) x2, (float) y3);
    bar3dRight.lineTo((float) x2, (float) y1);
    bar3dRight.lineTo((float) x3, (float) y0);
    bar3dRight.lineTo((float) x3, (float) y2);
    bar3dRight.closePath();
    return bar3dRight;
}

private GeneralPath createBar3DTop(Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();

    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();
    return bar3dTop;
}

private void drawBar3DRight(Graphics2D g2, GeneralPath bar3dRight, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    if (itemPaint instanceof Color) {
        g2.setPaint(((Color) itemPaint).darker());
    }
    g2.fill(bar3dRight);
}

private void drawBar3DTop(Graphics2D g2, GeneralPath bar3dTop, int row, int column) {
    g2.fill(bar3dTop);
}

private boolean shouldDrawBarOutline(CategoryItemRendererState state) {
    return isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD;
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath barOutline = createBarOutline(bar);
        addItemEntity(entities, dataset, row, column, barOutline);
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