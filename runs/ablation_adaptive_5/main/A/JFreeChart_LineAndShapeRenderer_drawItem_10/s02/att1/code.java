public void drawItem(Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
        ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
        int pass) {

    if (!isDrawableItem(state, dataset, row, column)) {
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
    double x = calculateDomainCoordinate(domainAxis, dataArea, plot, dataset,
            column, visibleRow, state.getVisibleSeriesCount());
    double y = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge());

    if (pass == 0) {
        drawLine(g2, dataArea, plot, domainAxis, rangeAxis, dataset,
                row, column, visibleRow, state.getVisibleSeriesCount(),
                x, y, orientation);
    } else if (pass == 1) {
        drawShapeAndLabel(g2, state, plot, dataset, row, column,
                x, y, value, orientation);
    }
}

private boolean isDrawableItem(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column) {

    return getItemVisible(row, column)
            && (getItemLineVisible(row, column)
                    || getItemShapeVisible(row, column));
}

private double calculateDomainCoordinate(CategoryAxis domainAxis,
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

private void drawLine(Graphics2D g2, Rectangle2D dataArea,
        CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset, int row, int column, int visibleRow,
        int visibleRowCount, double x, double y,
        PlotOrientation orientation) {

    if (!getItemLineVisible(row, column) || column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double previousX = calculateDomainCoordinate(
            domainAxis, dataArea, plot, dataset, column - 1,
            visibleRow, visibleRowCount);
    double previousY = rangeAxis.valueToJava2D(
            previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    Line2D line = createLine(
            previousX, previousY, x, y, orientation);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createLine(double x0, double y0, double x1, double y1,
        PlotOrientation orientation) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }

    return new Line2D.Double(x0, y0, x1, y1);
}

private void drawShapeAndLabel(Graphics2D g2,
        CategoryItemRendererState state, CategoryPlot plot,
        CategoryDataset dataset, int row, int column, double x, double y,
        double value, PlotOrientation orientation) {

    Shape shape = createTranslatedItemShape(
            row, column, x, y, orientation);

    if (getItemShapeVisible(row, column)) {
        drawItemShape(g2, shape, row, column);
    }

    drawLabelIfVisible(
            g2, dataset, row, column, x, y, value, orientation);
    updateCrosshair(state, plot, dataset, row, column,
            x, y, value, orientation);
    addEntityIfRequired(state, dataset, row, column, shape);
}

private Shape createTranslatedItemShape(int row, int column,
        double x, double y, PlotOrientation orientation) {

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

private void drawLabelIfVisible(Graphics2D g2, CategoryDataset dataset,
        int row, int column, double x, double y, double value,
        PlotOrientation orientation) {

    if (!isItemLabelVisible(row, column)) {
        return;
    }

    boolean negative = value < 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, negative);
    } else {
        drawItemLabel(g2, orientation, dataset, row, column,
                x, y, negative);
    }
}

private void updateCrosshair(CategoryItemRendererState state,
        CategoryPlot plot, CategoryDataset dataset, int row, int column,
        double x, double y, double value, PlotOrientation orientation) {

    updateCrosshairValues(
            state.getCrosshairState(),
            dataset.getRowKey(row),
            dataset.getColumnKey(column),
            value,
            plot.indexOf(dataset),
            x,
            y,
            orientation);
}

private void addEntityIfRequired(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column, Shape shape) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, shape);
    }
}