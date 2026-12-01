public void drawItem(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            int pass)
{

        // do nothing if item is not visible
        if (!getItemVisible(row, column)) {
            return;
        }

        // do nothing if both the line and shape are not visible
        if (!getItemLineVisible(row, column)
                && !getItemShapeVisible(row, column)) {
            return;
        }

        // nothing is drawn for null...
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

        // current data point...
        double x1 = calculateXCoordinate(domainAxis, dataset, 
                dataArea, plot, visibleRow, visibleRowCount, column);
        double value = v.doubleValue();
        double y1 = rangeAxis.valueToJava2D(value, dataArea,
                plot.getRangeAxisEdge());

        if (pass == 0 && getItemLineVisible(row, column)) {
            drawLineSegment(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                    dataset, row, column, orientation, x1, y1);
        }

        if (pass == 1) {
            drawShapeAndLabel(g2, state, dataArea, plot, dataset, row, column, 
                    orientation, x1, y1, value);
        }

    }

    private double calculateXCoordinate(CategoryAxis domainAxis, 
            CategoryDataset dataset, Rectangle2D dataArea, CategoryPlot plot,
            int visibleRow, int visibleRowCount, int column) {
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

    private void drawLineSegment(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis,
            ValueAxis rangeAxis, CategoryDataset dataset, int row, int column,
            PlotOrientation orientation, double x1, double y1) {
        if (column != 0) {
            Number previousValue = dataset.getValue(row, column - 1);
            if (previousValue != null) {
                // previous data point...
                double previous = previousValue.doubleValue();
                double x0 = calculateXCoordinate(domainAxis, dataset, 
                        dataArea, plot, state.getVisibleSeriesIndex(row), 
                        state.getVisibleSeriesCount(), column - 1);
                double y0 = rangeAxis.valueToJava2D(previous, dataArea,
                        plot.getRangeAxisEdge());

                Line2D line = createLine(orientation, x0, y0, x1, y1);
                g2.setPaint(getItemPaint(row, column));
                g2.setStroke(getItemStroke(row, column));
                g2.draw(line);
            }
        }
    }

    private Line2D createLine(PlotOrientation orientation, double x0, double y0, 
            double x1, double y1) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Line2D.Double(y0, x0, y1, x1);
        }
        else { // VERTICAL
            return new Line2D.Double(x0, y0, x1, y1);
        }
    }

    private void drawShapeAndLabel(Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, 
            int row, int column, PlotOrientation orientation, 
            double x1, double y1, double value) {
        Shape shape = getItemShape(row, column);
        shape = translateShape(orientation, shape, x1, y1);

        if (getItemShapeVisible(row, column)) {
            fillShape(g2, row, column, shape);
            if (this.drawOutlines) {
                drawShapeOutline(g2, row, column, shape);
            }
        }

        // draw the item label if there is one...
        if (isItemLabelVisible(row, column)) {
            drawItemLabel(g2, orientation, dataset, row, column, 
                    getXLabelCoord(orientation, x1, y1),
                    getYLabelCoord(orientation, x1, y1), 
                    (value < 0.0));
        }

        // submit the current data point as a crosshair candidate
        int datasetIndex = plot.indexOf(dataset);
        updateCrosshairValues(state.getCrosshairState(),
                dataset.getRowKey(row), dataset.getColumnKey(column),
                value, datasetIndex, x1, y1, orientation);

        // add an item entity, if this information is being collected
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, shape);
        }
    }

    private Shape translateShape(PlotOrientation orientation, Shape shape, 
            double x, double y) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            return ShapeUtilities.createTranslatedShape(shape, y, x);
        }
        else { // VERTICAL
            return ShapeUtilities.createTranslatedShape(shape, x, y);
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
        if (this.useOutlinePaint) {
            g2.setPaint(getItemOutlinePaint(row, column));
        }
        else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }

    private double getXLabelCoord(PlotOrientation orientation, double x, double y) {
        return (orientation == PlotOrientation.HORIZONTAL) ? y : x;
    }

    private double getYLabelCoord(PlotOrientation orientation, double x, double y) {
        return (orientation == PlotOrientation.HORIZONTAL) ? x : y;
    }