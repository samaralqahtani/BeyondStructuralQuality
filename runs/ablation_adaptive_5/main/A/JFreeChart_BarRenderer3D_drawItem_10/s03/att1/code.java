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
    Rectangle2D adjustedDataArea = createAdjustedDataArea(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double[] barRange = calculateBarL0L1(value);
    if (barRange == null) {
        return;
    }

    Rectangle2D bar = createBar(
            plot, orientation, adjustedDataArea, domainAxis, rangeAxis,
            state, row, column, barRange);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    BarFaces faces = drawBarFaces(g2, bar, itemPaint);
    drawBarOutlines(g2, state, row, column, bar, faces);
    drawBarLabel(g2, dataset, plot, row, column, value, bar);
    addBarEntity(state, dataset, row, column, bar);
}

private Rectangle2D createAdjustedDataArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
            dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D createBar(CategoryPlot plot,
                              PlotOrientation orientation,
                              Rectangle2D adjustedDataArea,
                              CategoryAxis domainAxis,
                              ValueAxis rangeAxis,
                              CategoryItemRendererState state,
                              int row,
                              int column,
                              double[] barRange) {

    double barW0 = calculateBarW0(
            plot, orientation, adjustedDataArea, domainAxis,
            state, row, column);

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedStart = rangeAxis.valueToJava2D(
            barRange[0], adjustedDataArea, rangeAxisEdge);
    double translatedEnd = rangeAxis.valueToJava2D(
            barRange[1], adjustedDataArea, rangeAxisEdge);

    double barL0 = Math.min(translatedStart, translatedEnd);
    double barLength = Math.abs(translatedEnd - translatedStart);
    double barWidth = state.getBarWidth();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, barWidth);
    }

    return new Rectangle2D.Double(
            barW0, barL0, barWidth, barLength);
}

private BarFaces drawBarFaces(Graphics2D g2,
                              Rectangle2D bar,
                              Paint itemPaint) {

    GeneralPath rightFace = null;
    if (hasLength(bar)) {
        rightFace = createRightFace(bar);
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(rightFace);
    }

    GeneralPath topFace = createTopFace(bar);
    g2.fill(topFace);

    return new BarFaces(rightFace, topFace);
}

private boolean hasLength(Rectangle2D bar) {
    return bar.getWidth() > 0.0 && bar.getHeight() > 0.0;
}

private GeneralPath createRightFace(Rectangle2D bar) {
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

private void drawBarOutlines(Graphics2D g2,
                             CategoryItemRendererState state,
                             int row,
                             int column,
                             Rectangle2D bar,
                             BarFaces faces) {

    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);

    if (faces.right != null) {
        g2.draw(faces.right);
    }
    g2.draw(faces.top);
}

private void drawBarLabel(Graphics2D g2,
                          CategoryDataset dataset,
                          CategoryPlot plot,
                          int row,
                          int column,
                          double value,
                          Rectangle2D bar) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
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

    addItemEntity(
            entities, dataset, row, column, createBarOutline(bar));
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

    GeneralPath outline = new GeneralPath();
    outline.moveTo((float) x0, (float) y3);
    outline.lineTo((float) x0, (float) y1);
    outline.lineTo((float) x1, (float) y0);
    outline.lineTo((float) x3, (float) y0);
    outline.lineTo((float) x3, (float) y2);
    outline.lineTo((float) x2, (float) y3);
    outline.closePath();
    return outline;
}

private static final class BarFaces {
    private final GeneralPath right;
    private final GeneralPath top;

    private BarFaces(GeneralPath right, GeneralPath top) {
        this.right = right;
        this.top = top;
    }
}