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
    Rectangle2D adjusted = getAdjustedDataArea(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis, state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    double barL0 = calculateBarL0(barL0L1, rangeAxis, adjusted, plot.getRangeAxisEdge());
    double barLength = calculateBarLength(barL0L1, rangeAxis, adjusted, plot.getRangeAxisEdge());

    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, barLength, state.getBarWidth());
    drawBar(g2, bar, getItemPaint(row, column));

    draw3DEffects(g2, bar, getItemPaint(row, column), barLength);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, row, column);
    }

    drawItemLabelIfNeeded(g2, dataset, row, column, plot, bar, value);

    addEntityIfNeeded(state, dataset, row, column, bar);
}

private Rectangle2D getAdjustedDataArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
        dataArea.getX(),
        dataArea.getY() + getYOffset(),
        dataArea.getWidth() - getXOffset(),
        dataArea.getHeight() - getYOffset()
    );
}

private double calculateBarL0(double[] barL0L1, ValueAxis rangeAxis, Rectangle2D adjusted, RectangleEdge edge) {
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return Math.min(transL0, transL1);
}

private double calculateBarLength(double[] barL0L1, ValueAxis rangeAxis, Rectangle2D adjusted, RectangleEdge edge) {
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return Math.abs(transL1 - transL0);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, double barL0, double barLength, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, Paint itemPaint) {
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void draw3DEffects(Graphics2D g2, Rectangle2D bar, Paint itemPaint, double barLength) {
    if (barLength <= 0.0) {
        return;
    }

    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath bar3dRight = create3DRightPath(x2, y3, x1, y0, x3, y2);
    GeneralPath bar3dTop = create3DTopPath(x0, y1, x1, y0, x3, x2);

    if (itemPaint instanceof Color) {
        g2.setPaint(((Color) itemPaint).darker());
    }
    g2.fill(bar3dRight);
    g2.fill(bar3dTop);
}

private GeneralPath create3DRightPath(double x2, double y3, double x1, double y0, double x3, double y2) {
    GeneralPath path = new GeneralPath();
    path.moveTo((float) x2, (float) y3);
    path.lineTo((float) x2, (float) y1);
    path.lineTo((float) x3, (float) y0);
    path.lineTo((float) x3, (float) y2);
    path.closePath();
    return path;
}

private GeneralPath create3DTopPath(double x0, double y1, double x1, double y0, double x3, double x2) {
    GeneralPath path = new GeneralPath();
    path.moveTo((float) x0, (float) y1);
    path.lineTo((float) x1, (float) y0);
    path.lineTo((float) x3, (float) y0);
    path.lineTo((float) x2, (float) y1);
    path.closePath();
    return path;
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
}

private void drawItemLabelIfNeeded(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addEntityIfNeeded(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath barOutline = createBarOutlinePath(bar);
        addItemEntity(entities, dataset, row, column, barOutline);
    }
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

    GeneralPath path = new GeneralPath();
    path.moveTo((float) x0, (float) y3);
    path.lineTo((float) x0, (float) y1);
    path.lineTo((float) x1, (float) y0);
    path.lineTo((float) x3, (float) y0);
    path.lineTo((float) x3, (float) y2);
    path.lineTo((float) x2, (float) y3);
    path.closePath();
    return path;
}