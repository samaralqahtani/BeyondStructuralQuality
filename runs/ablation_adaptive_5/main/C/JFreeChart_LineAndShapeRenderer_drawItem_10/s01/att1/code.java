public void drawItem(Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
        ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
        int pass) {

    if (!getItemVisible(row, column)) {
        return;
    }

    boolean lineVisible = getItemLineVisible(row, column);
    boolean shapeVisible = getItemShapeVisible(row, column);
    if (!lineVisible && !shapeVisible) {
        return;
    }

    Number itemValue = dataset.getValue(row, column);
    if (itemValue == null) {
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double value = itemValue.doubleValue();
    double x = calculateItemX(domainAxis, dataArea, plot, dataset, state,
            visibleRow, column);
    double y = rangeAxis.valueToJava2D(value, dataArea,
            plot.getRangeAxisEdge());

    if (pass == 0 && lineVisible) {
        drawItemLine(g2, dataArea, plot, domainAxis, rangeAxis, dataset,
                state, row, column, visibleRow, orientation, x, y);
    }
    else if (pass == 1) {
        drawItemShapeAndDetails(g2, state, plot, dataset, row, column,
                orientation, value, x, y, shapeVisible);
    }
}

private double calculateItemX(CategoryAxis domainAxis, Rectangle2D dataArea,
        CategoryPlot plot, CategoryDataset dataset,
        CategoryItemRendererState state, int visibleRow, int column) {

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column,
                dataset.getColumnCount(), visibleRow,
                state.getVisibleSeriesCount(), this.itemMargin, dataArea,
                plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea,
            plot.getDomainAxisEdge());
}

private void drawItemLine(Graphics2D g2, Rectangle2D dataArea,
        CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset, CategoryItemRendererState state, int row,
        int column, int visibleRow, PlotOrientation orientation,
        double x, double y) {

    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateItemX(domainAxis, dataArea, plot, dataset,
            state, visibleRow, column - 1);
    double previousY = rangeAxis.valueToJava2D(previousValue.doubleValue(),
            dataArea, plot.getRangeAxisEdge());

    Line2D line = createLine(orientation, previousX, previousY, x, y);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0,
        double x1, double y1) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    return new Line2D.Double(x0, y0, x1, y1);
}

private void drawItemShapeAndDetails(Graphics2D g2,
        CategoryItemRendererState state, CategoryPlot plot,
        CategoryDataset dataset, int row, int column,
        PlotOrientation orientation, double value, double x, double y,
        boolean shapeVisible) {

    Shape shape = createTranslatedItemShape(row, column, orientation, x, y);

    if (shapeVisible) {
        drawItemShape(g2, shape, row, column);
    }

    drawItemLabelIfVisible(g2, dataset, row, column, orientation,
            value, x, y);

    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, x, y, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}

private Shape createTranslatedItemShape(int row, int column,
        PlotOrientation orientation, double x, double y) {

    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    }
    return shape;
}

private void drawItemShape(Graphics2D g2, Shape shape, int row, int column) {
    if (getItemShapeFilled(row, column)) {
        Paint fillPaint = this.useFillPaint
                ? getItemFillPaint(row, column)
                : getItemPaint(row, column);
        g2.setPaint(fillPaint);
        g2.fill(shape);
    }

    if (this.drawOutlines) {
        Paint outlinePaint = this.useOutlinePaint
                ? getItemOutlinePaint(row, column)
                : getItemPaint(row, column);
        g2.setPaint(outlinePaint);
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset,
        int row, int column, PlotOrientation orientation, double value,
        double x, double y) {

    if (!isItemLabelVisible(row, column)) {
        return;
    }

    boolean negative = value < 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column, y, x, negative);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        drawItemLabel(g2, orientation, dataset, row, column, x, y, negative);
    }
}