public void drawItem(Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
        ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
        int pass) {

    if (!isItemDrawable(state, dataset, row, column)) {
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
    double x = calculateItemX(domainAxis, dataArea, plot, dataset, column,
            visibleRow, state.getVisibleSeriesCount());
    double y = rangeAxis.valueToJava2D(value, dataArea,
            plot.getRangeAxisEdge());

    if (pass == 0) {
        drawItemLine(g2, dataArea, plot, domainAxis, rangeAxis, dataset,
                row, column, visibleRow, state.getVisibleSeriesCount(),
                orientation, x, y);
    }
    else if (pass == 1) {
        drawItemShapeAndDetails(g2, state, plot, dataset, row, column,
                orientation, value, x, y);
    }
}

private boolean isItemDrawable(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column) {

    return getItemVisible(row, column)
            && (getItemLineVisible(row, column)
                    || getItemShapeVisible(row, column));
}

private double calculateItemX(CategoryAxis domainAxis, Rectangle2D dataArea,
        CategoryPlot plot, CategoryDataset dataset, int column,
        int visibleRow, int visibleRowCount) {

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column,
                dataset.getColumnCount(), visibleRow, visibleRowCount,
                this.itemMargin, dataArea, plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea,
            plot.getDomainAxisEdge());
}

private void drawItemLine(Graphics2D g2, Rectangle2D dataArea,
        CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset, int row, int column, int visibleRow,
        int visibleRowCount, PlotOrientation orientation, double x,
        double y) {

    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateItemX(domainAxis, dataArea, plot, dataset,
            column - 1, visibleRow, visibleRowCount);
    double previousY = rangeAxis.valueToJava2D(previousValue.doubleValue(),
            dataArea, plot.getRangeAxisEdge());

    Line2D line;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(previousY, previousX, y, x);
    }
    else {
        line = new Line2D.Double(previousX, previousY, x, y);
    }

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void drawItemShapeAndDetails(Graphics2D g2,
        CategoryItemRendererState state, CategoryPlot plot,
        CategoryDataset dataset, int row, int column,
        PlotOrientation orientation, double value, double x, double y) {

    Shape shape = createTranslatedItemShape(row, column, orientation, x, y);

    if (getItemShapeVisible(row, column)) {
        drawItemShape(g2, shape, row, column);
    }

    drawItemLabelIfVisible(g2, dataset, row, column, orientation, value,
            x, y);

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

private void drawItemLabelIfVisible(Graphics2D g2,
        CategoryDataset dataset, int row, int column,
        PlotOrientation orientation, double value, double x, double y) {

    if (!isItemLabelVisible(row, column)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column, y, x,
                value < 0.0);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        drawItemLabel(g2, orientation, dataset, row, column, x, y,
                value < 0.0);
    }
}