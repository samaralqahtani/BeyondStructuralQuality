public void drawItem(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
                     ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                     int pass) {

    if (!isItemVisible(row, column, dataset, state)) {
        return;
    }

    double x1 = calculateX1(domainAxis, dataArea, plot, dataset, row, column, state);
    double y1 = calculateY1(rangeAxis, dataArea, plot, dataset, row, column);

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, domainAxis, rangeAxis, dataArea, plot, dataset, row, column, x1, y1);
    }

    if (pass == 1) {
        drawShape(g2, plot, dataset, row, column, x1, y1);
    }
}

private boolean isItemVisible(int row, int column, CategoryDataset dataset, CategoryItemRendererState state) {
    return getItemVisible(row, column)
            && (getItemLineVisible(row, column) || getItemShapeVisible(row, column))
            && dataset.getValue(row, column) != null
            && state.getVisibleSeriesIndex(row) >= 0;
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();

    return this.useSeriesOffset
            ? domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge())
            : domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateY1(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column) {
    double value = dataset.getValue(row, column).doubleValue();
    return rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
}

private void drawLine(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column, double x1, double y1) {
    if (column != 0) {
        Number previousValue = dataset.getValue(row, column - 1);
        if (previousValue != null) {
            double x0 = calculateX0(domainAxis, dataArea, plot, dataset, row, column);
            double y0 = calculateY0(rangeAxis, dataArea, plot, previousValue.doubleValue());
            Line2D line = createLine(plot.getOrientation(), x0, y0, x1, y1);

            g2.setPaint(getItemPaint(row, column));
            g2.setStroke(getItemStroke(row, column));
            g2.draw(line);
        }
    }
}

private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();

    return this.useSeriesOffset
            ? domainAxis.getCategorySeriesMiddle(column - 1, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge())
            : domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateY0(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double previousValue) {
    return rangeAxis.valueToJava2D(previousValue, dataArea, plot.getRangeAxisEdge());
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, double x1, double y1) {
    return orientation == PlotOrientation.HORIZONTAL
            ? new Line2D.Double(y0, x0, y1, x1)
            : new Line2D.Double(x0, y0, x1, y1);
}

private void drawShape(Graphics2D g2, CategoryPlot plot, CategoryDataset dataset, int row, int column, double x1, double y1) {
    Shape shape = createShape(plot.getOrientation(), getItemShape(row, column), x1, y1);

    if (getItemShapeVisible(row, column)) {
        fillShape(g2, row, column, shape);
        drawShapeOutline(g2, row, column, shape);
    }

    drawItemLabel(g2, plot.getOrientation(), dataset, row, column, x1, y1);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), dataset.getValue(row, column).doubleValue(), plot.indexOf(dataset), x1, y1, plot.getOrientation());
    addItemEntity(state.getEntityCollection(), dataset, row, column, shape);
}

private Shape createShape(PlotOrientation orientation, Shape shape, double x1, double y1) {
    return orientation == PlotOrientation.HORIZONTAL
            ? ShapeUtilities.createTranslatedShape(shape, y1, x1)
            : ShapeUtilities.createTranslatedShape(shape, x1, y1);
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

private void drawItemLabel(Graphics2D g2, PlotOrientation orientation, CategoryDataset dataset, int row, int column, double x, double y) {
    if (isItemLabelVisible(row, column)) {
        double value = dataset.getValue(row, column).doubleValue();
        drawItemLabel(g2, orientation, dataset, row, column, orientation == PlotOrientation.HORIZONTAL ? y : x, orientation == PlotOrientation.HORIZONTAL ? x : y, value < 0.0);
    }
}