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

    double barW0 = calculateBarW0(
            plot, orientation, adjustedArea, domainAxis, state, row, column);
    double[] barRange = calculateBarL0L1(value);
    if (barRange == null) {
        return;
    }

    Rectangle2D bar = createBar(
            rangeAxis, plot.getRangeAxisEdge(), adjustedArea, orientation,
            state.getBarWidth(), barW0, barRange);

    Bar3DGeometry geometry = new Bar3DGeometry(
            bar, getXOffset(), getYOffset(), bar.getLength() > 0.0);

    drawBar(g2, bar, geometry, row, column);
    drawBarOutline(g2, state, bar, geometry, row, column);
    drawLabel(g2, dataset, plot, bar, value, row, column);
    addEntity(state, dataset, geometry, row, column);
}

private Rectangle2D createAdjustedDataArea(Rectangle2D dataArea) {
    return new Rectangle2D.Double(
            dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private Rectangle2D createBar(ValueAxis rangeAxis,
                              RectangleEdge rangeAxisEdge,
                              Rectangle2D dataArea,
                              PlotOrientation orientation,
                              double barWidth,
                              double barW0,
                              double[] barRange) {

    double translatedStart = rangeAxis.valueToJava2D(
            barRange[0], dataArea, rangeAxisEdge);
    double translatedEnd = rangeAxis.valueToJava2D(
            barRange[1], dataArea, rangeAxisEdge);

    double barL0 = Math.min(translatedStart, translatedEnd);
    double barLength = Math.abs(translatedEnd - translatedStart);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, barWidth);
    }

    return new Rectangle2D.Double(
            barW0, barL0, barWidth, barLength);
}

private void drawBar(Graphics2D g2,
                     Rectangle2D bar,
                     Bar3DGeometry geometry,
                     int row,
                     int column) {

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (geometry.rightFace != null) {
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(geometry.rightFace);
    }

    g2.fill(geometry.topFace);
}

private void drawBarOutline(Graphics2D g2,
                            CategoryItemRendererState state,
                            Rectangle2D bar,
                            Bar3DGeometry geometry,
                            int row,
                            int column) {

    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);

    if (geometry.rightFace != null) {
        g2.draw(geometry.rightFace);
    }
    g2.draw(geometry.topFace);
}

private void drawLabel(Graphics2D g2,
                       CategoryDataset dataset,
                       CategoryPlot plot,
                       Rectangle2D bar,
                       double value,
                       int row,
                       int column) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void addEntity(CategoryItemRendererState state,
                       CategoryDataset dataset,
                       Bar3DGeometry geometry,
                       int row,
                       int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(
                entities, dataset, row, column, geometry.createOutline());
    }
}

private static final class Bar3DGeometry {

    private final double x0;
    private final double x1;
    private final double x2;
    private final double x3;
    private final double y0;
    private final double y1;
    private final double y2;
    private final double y3;

    private final GeneralPath rightFace;
    private final GeneralPath topFace;

    private Bar3DGeometry(Rectangle2D bar,
                          double xOffset,
                          double yOffset,
                          boolean createRightFace) {

        this.x0 = bar.getMinX();
        this.x1 = this.x0 + xOffset;
        this.x2 = bar.getMaxX();
        this.x3 = this.x2 + xOffset;

        this.y0 = bar.getMinY() - yOffset;
        this.y1 = bar.getMinY();
        this.y2 = bar.getMaxY() - yOffset;
        this.y3 = bar.getMaxY();

        this.rightFace = createRightFace ? createRightFace() : null;
        this.topFace = createTopFace();
    }

    private GeneralPath createRightFace() {
        GeneralPath path = new GeneralPath();
        path.moveTo((float) this.x2, (float) this.y3);
        path.lineTo((float) this.x2, (float) this.y1);
        path.lineTo((float) this.x3, (float) this.y0);
        path.lineTo((float) this.x3, (float) this.y2);
        path.closePath();
        return path;
    }

    private GeneralPath createTopFace() {
        GeneralPath path = new GeneralPath();
        path.moveTo((float) this.x0, (float) this.y1);
        path.lineTo((float) this.x1, (float) this.y0);
        path.lineTo((float) this.x3, (float) this.y0);
        path.lineTo((float) this.x2, (float) this.y1);
        path.closePath();
        return path;
    }

    private GeneralPath createOutline() {
        GeneralPath path = new GeneralPath();
        path.moveTo((float) this.x0, (float) this.y3);
        path.lineTo((float) this.x0, (float) this.y1);
        path.lineTo((float) this.x1, (float) this.y0);
        path.lineTo((float) this.x3, (float) this.y0);
        path.lineTo((float) this.x3, (float) this.y2);
        path.lineTo((float) this.x2, (float) this.y3);
        path.closePath();
        return path;
    }
}