public void drawItem(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
                     ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                     int pass) {

    if (!isItemDrawable(row, column, dataset, state)) {
        return;
    }

    Number value = dataset.getValue(row, column);
    double x1 = calculateX1(domainAxis, dataset, dataArea, plot, row, column, state);
    double y1 = rangeAxis.valueToJava2D(value.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 0) {
        drawLineIfVisible(g2, dataset, domainAxis, rangeAxis, dataArea, plot, row, column, state, x1, y1);
    } else if (pass == 1) {
        drawShapeAndLabel(g2, dataset, plot, row, column, x1, y1, value.doubleValue(), state);
    }
}

private boolean isItemDrawable(int row, int column, CategoryDataset dataset, CategoryItemRendererState state) {
    return getItemVisible(row, column) &&
           (getItemLineVisible(row, column) || getItemShapeVisible(row, column)) &&
           dataset.getValue(row, column) != null &&
           state.getVisibleSeriesIndex(row) >= 0;
}

private double calculateX1(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea,
                           CategoryPlot plot, int row, int column, CategoryItemRendererState state) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(),
                visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private void drawLineIfVisible(Graphics2D g2, CategoryDataset dataset, CategoryAxis domainAxis,
                               ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot,
                               int row, int column, CategoryItemRendererState state, double x1, double y1) {
    if (getItemLineVisible(row, column) && column > 0) {
        Number previousValue = dataset.getValue(row, column - 1);
        if (previousValue != null) {
            double x0 = calculateX1(domainAxis, dataset, dataArea, plot, row, column - 1, state);
            double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());
            drawLine(g2, plot.getOrientation(), x0, y0, x1, y1, row, column);
        }
    }
}

private void drawLine(Graphics2D g2, PlotOrientation orientation, double x0, double y0, double x1, double y1, int row, int column) {
    Line2D line = (orientation == PlotOrientation.HORIZONTAL)
            ? new Line2D.Double(y0, x0, y1, x1)
            : new Line2D.Double(x0, y0, x1, y1);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void drawShapeAndLabel(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot,
                               int row, int column, double x1, double y1, double value,
                               CategoryItemRendererState state) {
    Shape shape = getItemShape(row, column);
    shape = translateShape(plot.getOrientation(), shape, x1, y1);

    if (getItemShapeVisible(row, column)) {
        fillAndOutlineShape(g2, shape, row, column);
    }

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, x1, y1, value < 0.0);
    }

    updateCrosshair(state, dataset, row, column, value, x1, y1, plot.getOrientation());
    addEntityIfRequired(state, dataset, row, column, shape);
}

private Shape translateShape(PlotOrientation orientation, Shape shape, double x, double y) {
    return (orientation == PlotOrientation.HORIZONTAL)
            ? ShapeUtilities.createTranslatedShape(shape, y, x)
            : ShapeUtilities.createTranslatedShape(shape, x, y);
}

private void fillAndOutlineShape(Graphics2D g2, Shape shape, int row, int column) {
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

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset,
                             int row, int column, double value, double x, double y, PlotOrientation orientation) {
    int datasetIndex = getPlot().indexOf(dataset);
    state.getCrosshairState().updateCrosshair(dataset.getRowKey(row), dataset.getColumnKey(column),
            value, datasetIndex, x, y, orientation);
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset,
                                 int row, int column, Shape shape) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}