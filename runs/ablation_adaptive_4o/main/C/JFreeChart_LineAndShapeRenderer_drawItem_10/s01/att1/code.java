public void drawItem(Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
        ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
        int pass) {

    if (!isItemDrawable(row, column, dataset, state)) {
        return;
    }

    Number value = dataset.getValue(row, column);
    double x1 = calculateXCoordinate(domainAxis, dataset, dataArea, plot, row, column, state);
    double y1 = rangeAxis.valueToJava2D(value.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, dataset, domainAxis, rangeAxis, dataArea, plot, row, column, state, x1, y1);
    }

    if (pass == 1) {
        Shape shape = createTranslatedShape(getItemShape(row, column), plot.getOrientation(), x1, y1);
        drawShape(g2, row, column, shape);
        drawItemLabelIfVisible(g2, plot.getOrientation(), dataset, row, column, x1, y1, value.doubleValue());
        updateCrosshair(state, dataset, row, column, value.doubleValue(), plot, x1, y1);
        addEntityIfRequired(state, dataset, row, column, shape);
    }
}

private boolean isItemDrawable(int row, int column, CategoryDataset dataset, CategoryItemRendererState state) {
    return getItemVisible(row, column) && (getItemLineVisible(row, column) || getItemShapeVisible(row, column))
            && dataset.getValue(row, column) != null && state.getVisibleSeriesIndex(row) >= 0;
}

private double calculateXCoordinate(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea,
        CategoryPlot plot, int row, int column, CategoryItemRendererState state) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();
    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount,
                this.itemMargin, dataArea, plot.getDomainAxisEdge());
    }
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawLine(Graphics2D g2, CategoryDataset dataset, CategoryAxis domainAxis, ValueAxis rangeAxis,
        Rectangle2D dataArea, CategoryPlot plot, int row, int column, CategoryItemRendererState state, double x1,
        double y1) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateXCoordinate(domainAxis, dataset, dataArea, plot, row, column - 1, state);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());
    Line2D line = createLine(plot.getOrientation(), x0, y0, x1, y1);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    return new Line2D.Double(x0, y0, x1, y1);
}

private Shape createTranslatedShape(Shape shape, PlotOrientation orientation, double x, double y) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    return ShapeUtilities.createTranslatedShape(shape, x, y);
}

private void drawShape(Graphics2D g2, int row, int column, Shape shape) {
    if (getItemShapeVisible(row, column)) {
        if (getItemShapeFilled(row, column)) {
            g2.setPaint(this.useFillPaint ? getItemFillPaint(row, column) : getItemPaint(row, column));
            g2.fill(shape);
        }
        if (this.drawOutlines) {
            g2.setPaint(this.useOutlinePaint ? getItemOutlinePaint(row, column) : getItemPaint(row, column));
            g2.setStroke(getItemOutlineStroke(row, column));
            g2.draw(shape);
        }
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, PlotOrientation orientation, CategoryDataset dataset, int row,
        int column, double x, double y, double value) {
    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column, x, y, value < 0.0);
    }
}

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column,
        double value, CategoryPlot plot, double x, double y) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, x, y, plot.getOrientation());
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, int row, int column,
        Shape shape) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}