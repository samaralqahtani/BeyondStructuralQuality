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
    Rectangle2D adjustedArea = createAdjustedDataArea(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    Rectangle2D bar = create3DBar(state, adjustedArea, plot, domainAxis,
            rangeAxis, orientation, row, column, barL0L1);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    GeneralPath rightFace = createRightFace(bar);
    if (rightFace != null) {
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(rightFace);
    }

    GeneralPath topFace = createTopFace(bar);
    g2.fill(topFace);

    draw3DBarOutline(g2, state, bar, rightFace, topFace, row, column);
    draw3DBarLabel(g2, dataset, plot, bar, value, row, column);
    add3DBarEntity(state, dataset, bar, row, column);
}

private Rectangle2D createAdjustedDataArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
            dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D create3DBar(CategoryItemRendererState state,
                                Rectangle2D adjustedArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                PlotOrientation orientation,
                                int row,
                                int column,
                                double[] barL0L1) {

    double barW0 = calculateBarW0(plot, orientation, adjustedArea,
            domainAxis, state, row, column);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double translatedL0 = rangeAxis.valueToJava2D(
            barL0L1[0], adjustedArea, edge);
    double translatedL1 = rangeAxis.valueToJava2D(
            barL0L1[1], adjustedArea, edge);

    double barL0 = Math.min(translatedL0, translatedL1);
    double barLength = Math.abs(translatedL1 - translatedL0);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, state.getBarWidth());
    }

    return new Rectangle2D.Double(
            barW0, barL0, state.getBarWidth(), barLength);
}

private GeneralPath createRightFace(Rectangle2D bar) {
    if (bar.getWidth() <= 0.0 || bar.getHeight() <= 0.0) {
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

private void draw3DBarOutline(Graphics2D g2,
                              CategoryItemRendererState state,
                              Rectangle2D bar,
                              GeneralPath rightFace,
                              GeneralPath topFace,
                              int row,
                              int column) {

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

private void draw3DBarLabel(Graphics2D g2,
                            CategoryDataset dataset,
                            CategoryPlot plot,
                            Rectangle2D bar,
                            double value,
                            int row,
                            int column) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void add3DBarEntity(CategoryItemRendererState state,
                            CategoryDataset dataset,
                            Rectangle2D bar,
                            int row,
                            int column) {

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