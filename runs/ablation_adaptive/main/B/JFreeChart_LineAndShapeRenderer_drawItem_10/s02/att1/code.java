public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass)
{

        if (!shouldDrawItem(row, column, dataset, state)) {
            return;
        }

        PlotOrientation orientation = plot.getOrientation();

        // current data point...
        double x1 = calculateX(domainAxis, dataArea, plot, dataset, row, column, state);
        double y1 = calculateY(rangeAxis, dataArea, plot, dataset, row, column);

        if (pass == 0 && getItemLineVisible(row, column)) {
            drawLine(g2, plot, domainAxis, rangeAxis, dataArea, orientation, dataset, row, column, x1, y1);
        }

        if (pass == 1) {
            drawShape(g2, plot, dataset, row, column, orientation, x1, y1, state);
        }
    }

    private boolean shouldDrawItem(int row, int column, CategoryDataset dataset, CategoryItemRendererState state) {
        // do nothing if item is not visible
        if (!getItemVisible(row, column)) {
            return false;
        }

        // do nothing if both the line and shape are not visible
        if (!getItemLineVisible(row, column)
                && !getItemShapeVisible(row, column)) {
            return false;
        }

        // nothing is drawn for null...
        Number v = dataset.getValue(row, column);
        if (v == null) {
            return false;
        }

        int visibleRow = state.getVisibleSeriesIndex(row);
        if (visibleRow < 0) {
            return false;
        }

        return true;
    }

    private double calculateX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
        int visibleRow = state.getVisibleSeriesIndex(row);
        int visibleRowCount = state.getVisibleSeriesCount();

        if (this.useSeriesOffset) {
            return domainAxis.getCategorySeriesMiddle(column,
                    dataset.getColumnCount(), visibleRow, visibleRowCount,
                    this.itemMargin, dataArea, plot.getDomainAxisEdge());
        }
        else {
            return domainAxis.getCategoryMiddle(column, getColumnCount(),
                    dataArea, plot.getDomainAxisEdge());
        }
    }

    private double calculateY(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int row, int column) {
        Number v = dataset.getValue(row, column);
        double value = v.doubleValue();
        return rangeAxis.valueToJava2D(value, dataArea,
                plot.getRangeAxisEdge());
    }

    private void drawLine(Graphics2D g2, CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, PlotOrientation orientation, CategoryDataset dataset, int row, int column, double x1, double y1) {
        if (column != 0) {
            Number previousValue = dataset.getValue(row, column - 1);
            if (previousValue != null) {
                // previous data point...
                double previous = previousValue.doubleValue();
                double x0 = calculateX(domainAxis, dataArea, plot, dataset, row, column - 1);
                double y0 = rangeAxis.valueToJava2D(previous, dataArea,
                        plot.getRangeAxisEdge());

                Line2D line = null;
                if (orientation == PlotOrientation.HORIZONTAL) {
                    line = new Line2D.Double(y0, x0, y1, x1);
                }
                else if (orientation == PlotOrientation.VERTICAL) {
                    line = new Line2D.Double(x0, y0, x1, y1);
                }
                g2.setPaint(getItemPaint(row, column));
                g2.setStroke(getItemStroke(row, column));
                g2.draw(line);
            }
        }
    }

    private void drawShape(Graphics2D g2, CategoryPlot plot, CategoryDataset dataset, int row, int column, PlotOrientation orientation, double x1, double y1, CategoryItemRendererState state) {
        Shape shape = getItemShape(row, column);
        if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
        }
        else if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
        }

        if (getItemShapeVisible(row, column)) {
            fillShape(g2, row, column, shape);
            drawShapeOutline(g2, row, column, shape);
        }

        // draw the item label if there is one...
        if (isItemLabelVisible(row, column)) {
            drawItemLabel(g2, orientation, dataset, row, column, x1, y1);
        }

        // submit the current data point as a crosshair candidate
        updateCrosshairValues(state, plot, dataset, row, column, x1, y1, orientation);

        // add an item entity, if this information is being collected
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, shape);
        }
    }

    private void fillShape(Graphics2D g2, int row, int column, Shape shape) {
        if (getItemShapeFilled(row, column)) {
            if (this.useFillPaint) {
                g2.setPaint(getItemFillPaint(row, column));
            }
            else {
                g2.setPaint(getItemPaint(row, column));
            }
            g2.fill(shape);
        }
    }

    private void drawShapeOutline(Graphics2D g2, int row, int column, Shape shape) {
        if (this.drawOutlines) {
            if (this.useOutlinePaint) {
                g2.setPaint(getItemOutlinePaint(row, column));
            }
            else {
                g2.setPaint(getItemPaint(row, column));
            }
            g2.setStroke(getItemOutlineStroke(row, column));
            g2.draw(shape);
        }
    }

    private void drawItemLabel(Graphics2D g2, PlotOrientation orientation, CategoryDataset dataset, int row, int column, double x, double y) {
        Number v = dataset.getValue(row, column);
        double value = v.doubleValue();
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, orientation, dataset, row, column, y,
                    x, (value < 0.0));
        }
        else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, dataset, row, column, x,
                    y, (value < 0.0));
        }
    }

    private void updateCrosshairValues(CategoryItemRendererState state, CategoryPlot plot, CategoryDataset dataset, int row, int column, double x1, double y1, PlotOrientation orientation) {
        Number v = dataset.getValue(row, column);
        double value = v.doubleValue();
        int datasetIndex = plot.indexOf(dataset);
        updateCrosshairValues(state.getCrosshairState(),
                dataset.getRowKey(row), dataset.getColumnKey(column),
                value, datasetIndex, x1, y1, orientation);
    }