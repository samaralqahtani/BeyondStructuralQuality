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
    Rectangle2D adjusted = adjustRectangle(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis, state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;  // the bar is not visible
    }

    double[] transL = calculateTransL(rangeAxis, adjusted, plot, barL0L1);
    Rectangle2D bar = drawBar(orientation, state, barW0, transL);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    draw3DBar(g2, itemPaint, bar, barLength);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, row, column, bar, bar3dRight, bar3dTop);
    }

    drawItemLabel(g2, dataset, row, column, plot, bar, value);

    addEntity(state, dataset, row, column, bar);
}

private Rectangle2D adjustRectangle(Rectangle2D dataArea) {
    return new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private double[] calculateTransL(ValueAxis rangeAxis, Rectangle2D adjusted, CategoryPlot plot, double[] barL0L1) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return new double[]{Math.min(transL0, transL1), Math.abs(transL1 - transL0)};
}

private Rectangle2D drawBar(PlotOrientation orientation, CategoryItemRendererState state, double barW0, double[] transL) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(transL[0], barW0, transL[1], state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, transL[0], state.getBarWidth(), transL[1]);
    }
}

private void draw3DBar(Graphics2D g2, Paint itemPaint, Rectangle2D bar, double barLength) {
    double[] xPoints = calculateXPoints(bar);
    double[] yPoints = calculateYPoints(bar);

    if (barLength > 0.0) {
        GeneralPath bar3dRight = create3DRightPath(xPoints, yPoints);
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(bar3dRight);
    }

    GeneralPath bar3dTop = create3DTopPath(xPoints, yPoints);
    g2.fill(bar3dTop);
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

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath barOutline = createBarOutline(bar);
        addItemEntity(entities, dataset, row, column, barOutline);
    }
}