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
        return;
    }

    double[] transL = calculateTransL(rangeAxis, adjusted, plot.getRangeAxisEdge(), barL0L1);
    double barL0 = Math.min(transL[0], transL[1]);
    double barLength = Math.abs(transL[1] - transL[0]);

    Rectangle2D bar = drawBar(orientation, barW0, barL0, state.getBarWidth(), barLength, g2, row, column);
    draw3DBar(bar, barLength, g2, row, column, itemPaint);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, row, column, bar);
    }

    drawItemLabel(g2, dataset, row, column, plot, bar, value);
    addItemEntity(state, dataset, row, column, bar);
}

private Rectangle2D adjustRectangle(Rectangle2D dataArea) {
    return new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private double[] calculateTransL(ValueAxis rangeAxis, Rectangle2D adjusted, RectangleEdge edge, double[] barL0L1) {
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return new double[]{transL0, transL1};
}

private Rectangle2D drawBar(PlotOrientation orientation, double barW0, double barL0, double barWidth, double barLength, Graphics2D g2, int row, int column) {
    Rectangle2D bar;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        bar = new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);
    return bar;
}

private void draw3DBar(Rectangle2D bar, double barLength, Graphics2D g2, int row, int column, Paint itemPaint) {
    double[] xPoints = {bar.getMinX(), bar.getMinX() + getXOffset(), bar.getMaxX(), bar.getMaxX() + getXOffset()};
    double[] yPoints = {bar.getMinY() - getYOffset(), bar.getMinY(), bar.getMaxY() - getYOffset(), bar.getMaxY()};

    if (barLength > 0.0) {
        draw3DRightBar(g2, xPoints, yPoints, itemPaint);
    }
    draw3DTopBar(g2, xPoints, yPoints);
}

private void draw3DRightBar(Graphics2D g2, double[] xPoints, double[] yPoints, Paint itemPaint) {
    GeneralPath bar3dRight = new GeneralPath();
    bar3dRight.moveTo((float) xPoints[2], (float) yPoints[3]);
    bar3dRight.lineTo((float) xPoints[2], (float) yPoints[1]);
    bar3dRight.lineTo((float) xPoints[3], (float) yPoints[0]);
    bar3dRight.lineTo((float) xPoints[3], (float) yPoints[2]);
    bar3dRight.closePath();

    if (itemPaint instanceof Color) {
        g2.setPaint(((Color) itemPaint).darker());
    }
    g2.fill(bar3dRight);
}

private void draw3DTopBar(Graphics2D g2, double[] xPoints, double[] yPoints) {
    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) xPoints[0], (float) yPoints[1]);
    bar3dTop.lineTo((float) xPoints[1], (float) yPoints[0]);
    bar3dTop.lineTo((float) xPoints[3], (float) yPoints[0]);
    bar3dTop.lineTo((float) xPoints[2], (float) yPoints[1]);
    bar3dTop.closePath();
    g2.fill(bar3dTop);
}

private void drawBarOutline(Graphics2D g2, int row, int column, Rectangle2D bar) {
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
}

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}