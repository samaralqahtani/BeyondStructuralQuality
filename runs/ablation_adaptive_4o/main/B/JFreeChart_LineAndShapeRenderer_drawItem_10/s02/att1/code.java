public void drawItem(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
                     ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
                     int pass) {

    if (!isItemDrawable(dataset, row, column)) {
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

    double x1 = calculateXCoordinate(domainAxis, dataset, column, visibleRow, state.getVisibleSeriesCount(), dataArea, plot);
    double y1 = rangeAxis.valueToJava2D(value.doubleValue(), dataArea, plot.getRangeAxisEdge());

    if (pass == 0 && getItemLineVisible(row, column)) {
        drawLine(g2, dataset, row, column, domainAxis, rangeAxis, dataArea, plot, x1, y1, state, visibleRow);
    }

    if (pass == 1) {
        drawShape(g2, dataset, row, column, x1, y1, plot.getOrientation());
        drawItemLabelIfVisible(g2, dataset, row, column, x1, y1, plot.getOrientation(), value.doubleValue());
        updateCrosshair(state, dataset, row, column, value.doubleValue(), x1, y1, plot.getOrientation(), plot);
        addEntityIfRequired(state, dataset, row, column, x1, y1);
    }
}

private boolean isItemDrawable(CategoryDataset dataset, int row, int column) {
    return getItemVisible(row, column) && (getItemLineVisible(row, column) || getItemShapeVisible(row, column));
}

private double calculateXCoordinate(CategoryAxis domainAxis, CategoryDataset dataset, int column, int visibleRow,
                                    int visibleRowCount, Rectangle2D dataArea, CategoryPlot plot) {
    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount,
                this.itemMargin, dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private void drawLine(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryAxis domainAxis,
                      ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double x1, double y1,
                      CategoryItemRendererState state, int visibleRow) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateXCoordinate(domainAxis, dataset, column - 1, visibleRow, state.getVisibleSeriesCount(), dataArea, plot);
    double y0 = rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = createLine(plot.getOrientation(), x0, y0, x1, y1);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else {
        return new Line2D.Double(x0, y0, x1, y1);
    }
}

private void drawShape(Graphics2D g2, CategoryDataset dataset, int row, int column, double x1, double y1,
                       PlotOrientation orientation) {
    Shape shape = getItemShape(row, column);
    shape = ShapeUtilities.createTranslatedShape(shape, orientation == PlotOrientation.HORIZONTAL ? y1 : x1,
            orientation == PlotOrientation.HORIZONTAL ? x1 : y1);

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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, double x1, double y1,
                                    PlotOrientation orientation, double value) {
    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, value < 0.0);
    }
}

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column,
                             double value, double x1, double y1, PlotOrientation orientation, CategoryPlot plot) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column),
            value, datasetIndex, x1, y1, orientation);
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, int row, int column,
                                 double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, getItemShape(row, column));
    }
}