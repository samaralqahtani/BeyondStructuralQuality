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

        double x1 = calculateX1(domainAxis, dataArea, plot, dataset, column, visibleRow, state.getVisibleSeriesCount());
        double y1 = calculateY1(rangeAxis, dataArea, plot, v.doubleValue());

        if (pass == 0 && getItemLineVisible(row, column)) {
            drawLine(g2, plot, domainAxis, rangeAxis, dataArea, dataset, row, column, visibleRow, state.getVisibleSeriesCount(), x1, y1);
        }

        if (pass == 1) {
            drawShape(g2, plot, dataset, row, column, x1, y1, state);
        }
    }

    private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
        return this.useSeriesOffset ? domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge()) : domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }

    private double calculateY1(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value) {
        return rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
    }

    private void drawLine(Graphics2D g2, CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryDataset dataset, int row, int column, int visibleRow, int visibleRowCount, double x1, double y1) {
        if (column != 0) {
            Number previousValue = dataset.getValue(row, column - 1);
            if (previousValue != null) {
                double x0 = calculateX0(domainAxis, dataArea, plot, dataset, column, visibleRow, visibleRowCount);
                double y0 = calculateY0(rangeAxis, dataArea, plot, previousValue.doubleValue());
                drawLineBasedOnOrientation(g2, plot, row, column, x0, y0, x1, y1);
            }
        }
    }

    private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
        return this.useSeriesOffset ? domainAxis.getCategorySeriesMiddle(column - 1, dataset.getColumnCount(), visibleRow, visibleRowCount, this.itemMargin, dataArea, plot.getDomainAxisEdge()) : domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    }

    private double calculateY0(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double previous) {
        return rangeAxis.valueToJava2D(previous, dataArea, plot.getRangeAxisEdge());
    }

    private void drawLineBasedOnOrientation(Graphics2D g2, CategoryPlot plot, int row, int column, double x0, double y0, double x1, double y1) {
        Line2D line = null;
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            line = new Line2D.Double(y0, x0, y1, x1);
        } else if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            line = new Line2D.Double(x0, y0, x1, y1);
        }
        g2.setPaint(getItemPaint(row, column));
        g2.setStroke(getItemStroke(row, column));
        g2.draw(line);
    }

    private void drawShape(Graphics2D g2, CategoryPlot plot, CategoryDataset dataset, int row, int column, double x1, double y1, CategoryItemRendererState state) {
        Shape shape = getShapeBasedOnOrientation(plot, row, column, x1, y1);
        drawShapeBasedOnVisibility(g2, row, column, shape);
        drawItemLabel(g2, plot, dataset, row, column, x1, y1);
        updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), v.doubleValue(), plot.indexOf(dataset), x1, y1, plot.getOrientation());
        addItemEntity(state.getEntityCollection(), dataset, row, column, shape);
    }

    private Shape getShapeBasedOnOrientation(CategoryPlot plot, int row, int column, double x1, double y1) {
        Shape shape = getItemShape(row, column);
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
        } else if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
        }
        return shape;
    }

    private void drawShapeBasedOnVisibility(Graphics2D g2, int row, int column, Shape shape) {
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

    private void drawItemLabel(Graphics2D g2, CategoryPlot plot, CategoryDataset dataset, int row, int column, double x1, double y1) {
        if (isItemLabelVisible(row, column)) {
            if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
                drawItemLabel(g2, plot.getOrientation(), dataset, row, column, y1, x1, (v.doubleValue() < 0.0));
            } else if (plot.getOrientation() == PlotOrientation.VERTICAL) {
                drawItemLabel(g2, plot.getOrientation(), dataset, row, column, x1, y1, (v.doubleValue() < 0.0));
            }
        }
    }

    private void addItemEntity(EntityCollection entities, CategoryDataset dataset, int row, int column, Shape shape) {
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, shape);
        }
    }