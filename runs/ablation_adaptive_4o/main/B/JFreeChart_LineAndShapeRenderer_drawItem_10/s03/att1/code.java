public void drawItem(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
                     ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                     int pass) {

    if (!shouldDrawItem(row, column, dataset)) {
        return;
    }

    Number value = dataset.getValue(row, column);
    if (value == null) {
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    double x1 = calculateX1(domainAxis, dataset, column, visibleRow, state.getVisibleSeriesCount(), dataArea, plot);
    double y1 = rangeAxis.valueToJava2D(value.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, dataset, row, column, domainAxis, rangeAxis, dataArea, plot, x1, y1, visibleRow, state.getVisibleSeriesCount());
    }

    if (pass == 1) {
        drawShape(g2, dataset, row, column, plot, x1, y1);
        drawItemLabelIfNeeded(g2, dataset, row, column, plot, x1, y1, value.doubleValue());
        updateCrosshair(state, dataset, row, column, value.doubleValue(), plot, x1, y1);
        addEntityIfNeeded(state, dataset, row, column, getItemShape(row, column), x1, y1, plot.getOrientation());
    }
}

private boolean shouldDrawItem(int row, int column, CategoryDataset dataset) {
    return getItemVisible(row, column) && (getItemLineVisible(row, column) || getItemShapeVisible(row, column));
}

private double calculateX1(CategoryAxis domainAxis, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount, Rectangle2D dataArea, CategoryPlot plot) {
    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge());
    }
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawLine(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double x1, double y1, int visibleRow, int visibleRowCount) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateX1(domainAxis, dataset, column - 1, visibleRow, visibleRowCount, dataArea, plot);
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

private void drawShape(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, double x1, double y1) {
    Shape shape = getItemShape(row, column);
    shape = translateShape(plot.getOrientation(), shape, x1, y1);

    if (getItemShapeVisible(row, column)) {
        fillShape(g2, row, column, shape);
        drawShapeOutline(g2, row, column, shape);
    }
}

private Shape translateShape(PlotOrientation orientation, Shape shape, double x, double y) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    return ShapeUtilities.createTranslatedShape(shape, x, y);
}

private void fillShape(Graphics2D g2, int row, int column, Shape shape) {
    if (getItemShapeFilled(row, column)) {
        g2.setPaint(this.useFillPaint ? getItemFillPaint(row, column) : getItemPaint(row, column));
        g2.fill(shape);
    }
}

private void drawShapeOutline(Graphics2D g2, int row, int column, Shape shape) {
    if (this.drawOutlines) {
        g2.setPaint(this.useOutlinePaint ? getItemOutlinePaint(row, column) : getItemPaint(row, column));
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
}

private void drawItemLabelIfNeeded(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, double x, double y, double value) {
    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, x, y, value < 0.0);
    }
}

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, CategoryPlot plot, double x, double y) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, x, y, plot.getOrientation());
}

private void addEntityIfNeeded(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Shape shape, double x, double y, PlotOrientation orientation) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, translateShape(orientation, shape, x, y));
    }
}