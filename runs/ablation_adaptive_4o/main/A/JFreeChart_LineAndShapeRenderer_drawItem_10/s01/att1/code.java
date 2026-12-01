public void drawItem(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
                     ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                     int pass) {

    if (!isDrawable(dataset, row, column)) {
        return;
    }

    Number value = dataset.getValue(row, column);
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();
    PlotOrientation orientation = plot.getOrientation();

    double x1 = calculateXCoordinate(domainAxis, dataset, column, visibleRow, visibleRowCount, dataArea, plot);
    double y1 = rangeAxis.valueToJava2D(value.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, dataset, row, column, domainAxis, rangeAxis, dataArea, plot, visibleRow, visibleRowCount, orientation, x1, y1);
    }

    if (pass == 1) {
        drawShape(g2, dataset, row, column, orientation, x1, y1);
        drawItemLabelIfVisible(g2, dataset, row, column, orientation, x1, y1, value.doubleValue());
        updateCrosshair(state, plot, dataset, row, column, value.doubleValue(), x1, y1, orientation);
        addEntityIfRequired(state, dataset, row, column, x1, y1);
    }
}

private boolean isDrawable(CategoryDataset dataset, int row, int column) {
    return getItemVisible(row, column) &&
           (getItemLineVisible(row, column) || getItemShapeVisible(row, column)) &&
           dataset.getValue(row, column) != null;
}

private double calculateXCoordinate(CategoryAxis domainAxis, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount, Rectangle2D dataArea, CategoryPlot plot) {
    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private void drawLine(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, int visibleRow, int visibleRowCount, PlotOrientation orientation, double x1, double y1) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateXCoordinate(domainAxis, dataset, column - 1, visibleRow, visibleRowCount, dataArea, plot);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = (orientation == PlotOrientation.HORIZONTAL)
            ? new Line2D.Double(y0, x0, y1, x1)
            : new Line2D.Double(x0, y0, x1, y1);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void drawShape(Graphics2D g2, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1) {
    Shape shape = getItemShape(row, column);
    shape = (orientation == PlotOrientation.HORIZONTAL)
            ? ShapeUtilities.createTranslatedShape(shape, y1, x1)
            : ShapeUtilities.createTranslatedShape(shape, x1, y1);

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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1, double value) {
    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, value < 0.0);
    }
}

private void updateCrosshair(CategoryItemRendererState state, CategoryPlot plot, CategoryDataset dataset, int row, int column, double value, double x1, double y1, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, x1, y1, orientation);
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        Shape shape = getItemShape(row, column);
        addItemEntity(entities, dataset, row, column, shape);
    }
}