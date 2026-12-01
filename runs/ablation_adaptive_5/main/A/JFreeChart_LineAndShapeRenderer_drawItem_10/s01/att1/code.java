public void drawItem(Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
        ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
        int pass) {

    if (!isDrawableItem(state, dataset, row, column)) {
        return;
    }

    Number itemValue = dataset.getValue(row, column);
    int visibleRow = state.getVisibleSeriesIndex(row);
    PlotOrientation orientation = plot.getOrientation();

    double x = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column, visibleRow,
            state.getVisibleSeriesCount());
    double value = itemValue.doubleValue();
    double y = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge());

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawItemLine(g2, dataArea, plot, domainAxis, rangeAxis, dataset,
                row, column, visibleRow, state.getVisibleSeriesCount(),
                orientation, x, y);
    } else if (pass == 1) {
        drawItemDetails(g2, state, plot, dataset, row, column,
                orientation, x, y, value);
    }
}

private boolean isDrawableItem(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column) {

    return getItemVisible(row, column)
            && (getItemLineVisible(row, column)
                    || getItemShapeVisible(row, column))
            && dataset.getValue(row, column) != null
            && state.getVisibleSeriesIndex(row) >= 0;
}

private double calculateCategoryPosition(CategoryAxis domainAxis,
        Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset,
        int column, int visibleRow, int visibleRowCount) {

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(
                column,
                dataset.getColumnCount(),
                visibleRow,
                visibleRowCount,
                this.itemMargin,
                dataArea,
                plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(
            column,
            getColumnCount(),
            dataArea,
            plot.getDomainAxisEdge());
}

private void drawItemLine(Graphics2D g2, Rectangle2D dataArea,
        CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset, int row, int column, int visibleRow,
        int visibleRowCount, PlotOrientation orientation,
        double x, double y) {

    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateCategoryPosition(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double previousY = rangeAxis.valueToJava2D(
            previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = createLine(
            orientation, previousX, previousY, x, y);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation,
        double x0, double y0, double x1, double y1) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    return new Line2D.Double(x0, y0, x1, y1);
}

private void drawItemDetails(Graphics2D g2,
        CategoryItemRendererState state, CategoryPlot plot,
        CategoryDataset dataset, int row, int column,
        PlotOrientation orientation, double x, double y, double value) {

    Shape shape = createItemShape(row, column, orientation, x, y);

    if (getItemShapeVisible(row, column)) {
        drawItemShape(g2, shape, row, column);
    }

    drawItemLabelIfVisible(
            g2, dataset, row, column, orientation, x, y, value);

    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(
            state.getCrosshairState(),
            dataset.getRowKey(row),
            dataset.getColumnKey(column),
            value,
            datasetIndex,
            x,
            y,
            orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}

private Shape createItemShape(int row, int column,
        PlotOrientation orientation, double x, double y) {

    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    return ShapeUtilities.createTranslatedShape(shape, x, y);
}

private void drawItemShape(Graphics2D g2, Shape shape,
        int row, int column) {

    if (getItemShapeFilled(row, column)) {
        g2.setPaint(this.useFillPaint
                ? getItemFillPaint(row, column)
                : getItemPaint(row, column));
        g2.fill(shape);
    }

    if (this.drawOutlines) {
        g2.setPaint(this.useOutlinePaint
                ? getItemOutlinePaint(row, column)
                : getItemPaint(row, column));
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2,
        CategoryDataset dataset, int row, int column,
        PlotOrientation orientation, double x, double y, double value) {

    if (!isItemLabelVisible(row, column)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, value < 0.0);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column,
                x, y, value < 0.0);
    }
}