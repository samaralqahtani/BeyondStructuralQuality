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
    double x = calculateCategoryPosition(domainAxis, dataArea, plot, dataset,
            column, visibleRow, state.getVisibleSeriesCount());
    double y = rangeAxis.valueToJava2D(value, dataArea,
            plot.getRangeAxisEdge());

    if (pass == 0) {
        drawLine(g2, dataArea, plot, domainAxis, rangeAxis, dataset, row,
                column, visibleRow, state.getVisibleSeriesCount(),
                orientation, x, y);
        return;
    }

    if (pass == 1) {
        drawItemDetails(g2, state, dataset, plot, row, column, orientation,
                value, x, y);
    }
}

private boolean isItemDrawable(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column) {

    return getItemVisible(row, column)
            && (getItemLineVisible(row, column)
                    || getItemShapeVisible(row, column));
}

private double calculateCategoryPosition(CategoryAxis domainAxis,
        Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset,
        int column, int visibleRow, int visibleRowCount) {

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column,
                dataset.getColumnCount(), visibleRow, visibleRowCount,
                this.itemMargin, dataArea, plot.getDomainAxisEdge());
    }
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea,
            plot.getDomainAxisEdge());
}

private void drawLine(Graphics2D g2, Rectangle2D dataArea,
        CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset, int row, int column, int visibleRow,
        int visibleRowCount, PlotOrientation orientation, double x1,
        double y1) {

    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateCategoryPosition(domainAxis, dataArea, plot, dataset,
            column - 1, visibleRow, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());
    Line2D line = createLine(orientation, x0, y0, x1, y1);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0,
        double x1, double y1) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Line2D.Double(x0, y0, x1, y1);
    }
    return null;
}

private void drawItemDetails(Graphics2D g2,
        CategoryItemRendererState state, CategoryDataset dataset,
        CategoryPlot plot, int row, int column,
        PlotOrientation orientation, double value, double x, double y) {

    Shape shape = createTranslatedItemShape(row, column, orientation, x, y);

    if (getItemShapeVisible(row, column)) {
        drawShape(g2, shape, row, column);
    }

    drawLabel(g2, dataset, row, column, orientation, value, x, y);
    updateItemCrosshair(state, dataset, plot, row, column, orientation,
            value, x, y);
    addItemEntity(state, dataset, row, column, shape);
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

private void drawShape(Graphics2D g2, Shape shape, int row, int column) {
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

private void drawLabel(Graphics2D g2, CategoryDataset dataset, int row,
        int column, PlotOrientation orientation, double value, double x,
        double y) {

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

private void updateItemCrosshair(CategoryItemRendererState state,
        CategoryDataset dataset, CategoryPlot plot, int row, int column,
        PlotOrientation orientation, double value, double x, double y) {

    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            plot.indexOf(dataset), x, y, orientation);
}

private void addItemEntity(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column, Shape shape) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}