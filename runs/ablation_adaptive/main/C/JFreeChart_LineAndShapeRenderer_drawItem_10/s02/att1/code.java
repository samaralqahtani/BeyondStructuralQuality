public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass) {

        if (!isItemVisible(row, column)) {
            return;
        }

        Number v = dataset.getValue(row, column);
        if (v == null) {
            return;
        }

        int visibleRow = state.getVisibleSeriesIndex(row);
        if (visibleRow < 0) {
            return;
        }
        int visibleRowCount = state.getVisibleSeriesCount();

        PlotOrientation orientation = plot.getOrientation();

        double x1 = calculateX(domainAxis, dataArea, plot, column, visibleRow, visibleRowCount, dataset.getColumnCount());
        double y1 = calculateY(rangeAxis, dataArea, plot, v.doubleValue());

        if (pass == 0 && getItemLineVisible(row, column)) {
            drawLine(g2, domainAxis, rangeAxis, dataArea, plot, orientation, row, column, visibleRow, visibleRowCount, dataset, x1, y1);
        }

        if (pass == 1) {
            drawShape(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, orientation, x1, y1, v.doubleValue());
        }
    }

    private double calculateX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column, int visibleRow, int visibleRowCount, int columnCount) {
        return this.useSeriesOffset ? domainAxis.getCategorySeriesMiddle(column, columnCount, visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge())
                : domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }

    private double calculateY(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value) {
        return rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
    }

    private void drawLine(Graphics2D g2, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, PlotOrientation orientation, int row, int column, int visibleRow, int visibleRowCount, CategoryDataset dataset, double x1, double y1) {
        if (column != 0) {
            Number previousValue = dataset.getValue(row, column - 1);
            if (previousValue != null) {
                double x0 = calculateX(domainAxis, dataArea, plot, column - 1, visibleRow, visibleRowCount, dataset.getColumnCount());
                double y0 = calculateY(rangeAxis, dataArea, plot, previousValue.doubleValue());

                Line2D line = orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y0, x0, y1, x1) : new Line2D.Double(x0, y0, x1, y1);

                g2.setPaint(getItemPaint(row, column));
                g2.setStroke(getItemStroke(row, column));
                g2.draw(line);
            }
        }
    }

    private void drawShape(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1, double value) {
        Shape shape = getItemShape(row, column);
        shape = orientation == PlotOrientation.HORIZONTAL ? ShapeUtilities.createTranslatedShape(shape, y1, x1) : ShapeUtilities.createTranslatedShape(shape, x1, y1);

        if (getItemShapeVisible(row, column)) {
            fillShape(g2, row, column, shape);
            drawShapeOutline(g2, row, column, shape);
        }

        if (isItemLabelVisible(row, column)) {
            drawItemLabel(g2, orientation, dataset, row, column, x1, y1, value);
        }

        updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, plot.indexOf(dataset), x1, y1, orientation);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, shape);
        }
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