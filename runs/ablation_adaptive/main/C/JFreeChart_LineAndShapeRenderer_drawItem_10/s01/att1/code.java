public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass)
{
        if (!shouldDrawItem(row, column, dataset, state)) {
            return;
        }

        PlotOrientation orientation = plot.getOrientation();
        double x1 = calculateX1(domainAxis, dataArea, plot, dataset, row, column, state);
        double y1 = calculateY1(rangeAxis, dataArea, plot, dataset, row, column);

        if (pass == 0 && getItemLineVisible(row, column)) {
            drawLine(g2, domainAxis, rangeAxis, dataArea, plot, orientation, dataset, row, column, x1, y1);
        }

        if (pass == 1) {
            drawShape(g2, domainAxis, rangeAxis, dataArea, plot, orientation, dataset, row, column, x1, y1);
        }
}

private boolean shouldDrawItem(int row, int column, CategoryDataset dataset, CategoryItemRendererState state) {
    if (!getItemVisible(row, column)) {
        return false;
    }

    if (!getItemLineVisible(row, column) && !getItemShapeVisible(row, column)) {
        return false;
    }

    if (dataset.getValue(row, column) == null) {
        return false;
    }

    if (state.getVisibleSeriesIndex(row) < 0) {
        return false;
    }

    return true;
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private double calculateY1(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column) {
    double value = dataset.getValue(row, column).doubleValue();
    return rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
}

private void drawLine(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, PlotOrientation orientation, CategoryDataset dataset, int row, int column, double x1, double y1) {
    if (column != 0) {
        Number previousValue = dataset.getValue(row, column - 1);
        if (previousValue != null) {
            double x0 = calculateX0(domainAxis, dataArea, plot, dataset, row, column);
            double y0 = calculateY0(rangeAxis, dataArea, plot, previousValue.doubleValue());

            Line2D line = null;
            if (orientation == PlotOrientation.HORIZONTAL) {
                line = new Line2D.Double(y0, x0, y1, x1);
            } else if (orientation == PlotOrientation.VERTICAL) {
                line = new Line2D.Double(x0, y0, x1, y1);
            }

            g2.setPaint(getItemPaint(row, column));
            g2.setStroke(getItemStroke(row, column));
            g2.draw(line);
        }
    }
}

private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    int visibleRowCount = state.getVisibleSeriesCount();

    if (this.useSeriesOffset) {
        return domainAxis.getCategorySeriesMiddle(column - 1, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge());
    } else {
        return domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }
}

private double calculateY0(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double previousValue) {
    return rangeAxis.valueToJava2D(previousValue, dataArea, plot.getRangeAxisEdge());
}

private void drawShape(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, PlotOrientation orientation, CategoryDataset dataset, int row, int column, double x1, double y1) {
    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
    }

    if (getItemShapeVisible(row, column)) {
        fillShape(g2, row, column, shape);
        drawShapeOutline(g2, row, column, shape);
    }

    drawItemLabel(g2, orientation, dataset, row, column, x1, y1);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, plot.indexOf(dataset), x1, y1, orientation);
    addItemEntity(state.getEntityCollection(), dataset, row, column, shape);
}

private void fillShape(Graphics2D g2, int row, int column, Shape shape) {
    if (getItemShapeFilled(row, column)) {
        if (this.useFillPaint) {
            g2.setPaint(getItemFillPaint(row, column));
        } else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.fill(shape);
    }
}

private void drawShapeOutline(Graphics2D g2, int row, int column, Shape shape) {
    if (this.drawOutlines) {
        if (this.useOutlinePaint) {
            g2.setPaint(getItemOutlinePaint(row, column));
        } else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
}

private void drawItemLabel(Graphics2D g2, PlotOrientation orientation, CategoryDataset dataset, int row, int column, double x, double y) {
    if (isItemLabelVisible(row, column)) {
        double value = dataset.getValue(row, column).doubleValue();
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, orientation, dataset, row, column, y, x, (value < 0.0));
        } else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, dataset, row, column, x, y, (value < 0.0));
        }
    }
}