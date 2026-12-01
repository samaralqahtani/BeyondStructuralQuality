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
    Rectangle2D adjusted = createAdjustedDataArea(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis,
            state, row, column);
    Rectangle2D bar = createBar(state, adjusted, plot, rangeAxis,
            orientation, barW0, barL0L1);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    double barLength = getBarLength(bar, orientation);
    GeneralPath rightFace = createRightFace(bar, barLength);
    GeneralPath topFace = createTopFace(bar);

    drawFaces(g2, itemPaint, rightFace, topFace);
    drawBarOutline(g2, state, row, column, bar, rightFace, topFace);
    drawBarItemLabel(g2, dataset, plot, row, column, value, bar);
    addBarEntity(state, dataset, row, column, bar);
}

private Rectangle2D createAdjustedDataArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
            dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D createBar(CategoryItemRendererState state,
                              Rectangle2D adjusted,
                              CategoryPlot plot,
                              ValueAxis rangeAxis,
                              PlotOrientation orientation,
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
    }

    return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(),
            barLength);
}

private double getBarLength(Rectangle2D bar,
                            PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return bar.getWidth();
    }
    return bar.getHeight();
}

private GeneralPath createRightFace(Rectangle2D bar, double barLength) {
    if (barLength <= 0.0) {
        return null;
    }

    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath face = new GeneralPath();
    face.moveTo((float) x2, (float) y3);
    face.lineTo((float) x2, (float) y1);
    face.lineTo((float) x3, (float) y0);
    face.lineTo((float) x3, (float) y2);
    face.closePath();
    return face;
}

private GeneralPath createTopFace(Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();

    GeneralPath face = new GeneralPath();
    face.moveTo((float) x0, (float) y1);
    face.lineTo((float) x1, (float) y0);
    face.lineTo((float) x3, (float) y0);
    face.lineTo((float) x2, (float) y1);
    face.closePath();
    return face;
}

private void drawFaces(Graphics2D g2,
                       Paint itemPaint,
                       GeneralPath rightFace,
                       GeneralPath topFace) {
    if (rightFace != null) {
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(rightFace);
    }
    g2.fill(topFace);
}

private void drawBarOutline(Graphics2D g2,
                            CategoryItemRendererState state,
                            int row,
                            int column,
                            Rectangle2D bar,
                            GeneralPath rightFace,
                            GeneralPath topFace) {
    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);

    if (rightFace != null) {
        g2.draw(rightFace);
    }
    g2.draw(topFace);
}

private void drawBarItemLabel(Graphics2D g2,
                              CategoryDataset dataset,
                              CategoryPlot plot,
                              int row,
                              int column,
                              double value,
                              Rectangle2D bar) {
    CategoryItemLabelGenerator generator
            = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void addBarEntity(CategoryItemRendererState state,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities == null) {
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

    GeneralPath outline = new GeneralPath();
    outline.moveTo((float) x0, (float) y3);
    outline.lineTo((float) x0, (float) y1);
    outline.lineTo((float) x1, (float) y0);
    outline.lineTo((float) x3, (float) y0);
    outline.lineTo((float) x3, (float) y2);
    outline.lineTo((float) x2, (float) y3);
    outline.closePath();

    addItemEntity(entities, dataset, row, column, outline);
}