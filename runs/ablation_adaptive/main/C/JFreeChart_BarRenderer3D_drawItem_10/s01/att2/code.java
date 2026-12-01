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

    Rectangle2D bar = drawBar(orientation, barW0, barL0, barLength, state.getBarWidth(), row, column, g2);
    drawBar3D(bar, orientation, row, column, g2, barLength);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private Rectangle2D calculateAdjustedArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D drawBar(PlotOrientation orientation, double barW0, double barL0, double barLength, double barWidth, int row, int column, Graphics2D g2) {
    Rectangle2D bar;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        bar = new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
    g2.setPaint(getItemPaint(row, column));
    g2.fill(bar);
    return bar;
}

private void drawBar3D(Rectangle2D bar, PlotOrientation orientation, int row, int column, Graphics2D g2, double barLength) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath bar3dRight = null;
    GeneralPath bar3dTop = null;
    if (barLength > 0.0) {
        bar3dRight = createRightPath(x2, y3, x2, y1, x3, y0, x3, y2);
        g2.setPaint(getDarkerPaint(row, column));
        g2.fill(bar3dRight);
    }

    bar3dTop = createTopPath(x0, y1, x1, y0, x3, y0, x2, y1);
    g2.fill(bar3dTop);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, bar3dRight, bar3dTop, row, column);
    }
}

private GeneralPath createRightPath(double x2, double y3, double x2a, double y1, double x3, double y0, double x3a, double y2) {
    GeneralPath path = new GeneralPath();
    path.moveTo((float) x2, (float) y3);
    path.lineTo((float) x2a, (float) y1);
    path.lineTo((float) x3, (float) y0);
    path.lineTo((float) x3a, (float) y2);
    path.closePath();
    return path;
}

private GeneralPath createTopPath(double x0, double y1, double x1, double y0, double x3, double y0a, double x2, double y1a) {
    GeneralPath path = new GeneralPath();
    path.moveTo((float) x0, (float) y1);
    path.lineTo((float) x1, (float) y0);
    path.lineTo((float) x3, (float) y0a);
    path.lineTo((float) x2, (float) y1a);
    path.closePath();
    return path;
}

private Paint getDarkerPaint(int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    if (itemPaint instanceof Color) {
        return ((Color) itemPaint).darker();
    }
    return itemPaint;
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

private void addItemEntity(EntityCollection entities, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) bar.getMinX(), (float) bar.getMaxY());
    barOutline.lineTo((float) bar.getMinX(), (float) bar.getMinY());
    barOutline.lineTo((float) bar.getMinX() + getXOffset(), (float) bar.getMinY() - getYOffset());
    barOutline.lineTo((float) bar.getMaxX() + getXOffset(), (float) bar.getMinY() - getYOffset());
    barOutline.lineTo((float) bar.getMaxX() + getXOffset(), (float) bar.getMaxY() - getYOffset());
    barOutline.lineTo((float) bar.getMaxX(), (float) bar.getMaxY());
    barOutline.closePath();
    addItemEntity(entities, dataset, row, column, barOutline);
}