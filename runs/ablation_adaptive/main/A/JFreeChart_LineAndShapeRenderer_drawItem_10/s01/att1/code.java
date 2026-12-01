public void drawItem(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
                     ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                     int pass) {

    if (!isItemVisible(row, column)) return;

    Number v = dataset.getValue(row, column);
    if (v == null) return;

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) return;
    int visibleRowCount = state.getVisibleSeriesCount();

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateX1(domainAxis, dataArea, plot, dataset, column, visibleRow, visibleRowCount);
    double y1 = calculateY1(rangeAxis, dataArea, plot, v);

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, dataset, domainAxis, rangeAxis, dataArea, plot, row, column, visibleRow, visibleRowCount, x1, y1, orientation);
    }

    if (pass == 1) {
        drawShape(g2, state, dataset, plot, row, column, x1, y1, orientation);
    }
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
    return this.useSeriesOffset ? domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge())
            : domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateY1(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Number v) {
    double value = v.doubleValue();
    return rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
}

private void drawLine(Graphics2D g2, CategoryDataset dataset, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, int row, int column, int visibleRow, int visibleRowCount, double x1, double y1, PlotOrientation orientation) {
    if (column != 0) {
        Number previousValue = dataset.getValue(row, column - 1);
        if (previousValue != null) {
            double previous = previousValue.doubleValue();
            double x0 = calculateX0(domainAxis, dataArea, plot, dataset, column, visibleRow, visibleRowCount);
            double y0 = rangeAxis.valueToJava2D(previous, dataArea, plot.getRangeAxisEdge());

            Line2D line = orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y0, x0, y1, x1) : new Line2D.Double(x0, y0, x1, y1);
            g2.setPaint(getItemPaint(row, column));
            g2.setStroke(getItemStroke(row, column));
            g2.draw(line);
        }
    }
}

private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
    return this.useSeriesOffset ? domainAxis.getCategorySeriesMiddle(column - 1, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge())
            : domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawShape(Graphics2D g2, CategoryItemRendererState state, CategoryDataset dataset, CategoryPlot plot, int row, int column, double x1, double y1, PlotOrientation orientation) {
    Shape shape = getItemShape(row, column);
    shape = orientation == PlotOrientation.HORIZONTAL ? ShapeUtilities.createTranslatedShape(shape, y1, x1) : ShapeUtilities.createTranslatedShape(shape, x1, y1);

    if (getItemShapeVisible(row, column)) {
        fillShape(g2, row, column, shape);
        drawShapeOutline(g2, row, column, shape);
    }

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, y1 < 0.0);
    }

    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), y1, plot.indexOf(dataset), x1, y1, orientation);
    addItemEntity(state, dataset, row, column, shape);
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

private void addItemEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Shape shape) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}