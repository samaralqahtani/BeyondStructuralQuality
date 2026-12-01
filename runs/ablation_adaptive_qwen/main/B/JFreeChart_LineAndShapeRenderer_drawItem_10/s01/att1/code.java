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
        double x1 = calculateXCoordinate(domainAxis, dataset, dataArea, 
                plot, visibleRow, visibleRowCount, column);
        
        double value = v.doubleValue();
        double y1 = rangeAxis.valueToJava2D(value, dataArea,
                plot.getRangeAxisEdge());

        if (pass == 0 && getItemLineVisible(row, column)) {
            drawLineSegment(g2, domainAxis, rangeAxis, dataset, dataArea, 
                    plot, row, column, visibleRow, visibleRowCount, 
                    orientation, x1, y1);
        }

        if (pass == 1) {
            drawShapeAndLabel(g2, dataset, dataArea, plot, row, column, 
                    orientation, x1, y1, value);
            
            // submit the current data point as a crosshair candidate
            int datasetIndex = plot.indexOf(dataset);
            updateCrosshairValues(state.getCrosshairState(),
                    dataset.getRowKey(row), dataset.getColumnKey(column),
                    value, datasetIndex, x1, y1, orientation);

            // add an item entity, if this information is being collected
            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                Shape shape = createItemShape(row, column, orientation, x1, y1);
                addItemEntity(entities, dataset, row, column, shape);
            }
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

    private void drawLineSegment(Graphics2D g2, CategoryAxis domainAxis, 
            ValueAxis rangeAxis, CategoryDataset dataset, Rectangle2D dataArea,
            CategoryPlot plot, int row, int column, int visibleRow, 
            int visibleRowCount, PlotOrientation orientation, 
            double x1, double y1) {
        if (column != 0) {
            Number previousValue = dataset.getValue(row, column - 1);
            if (previousValue != null) {
                // previous data point...
                double previous = previousValue.doubleValue();
                double x0;
                if (this.useSeriesOffset) {
                    x0 = domainAxis.getCategorySeriesMiddle(
                            column - 1, dataset.getColumnCount(),
                            visibleRow, visibleRowCount,
                            this.itemMargin, dataArea,
                            plot.getDomainAxisEdge());
                }
                else {
                    x0 = domainAxis.getCategoryMiddle(column - 1,
                            getColumnCount(), dataArea,
                            plot.getDomainAxisEdge());
                }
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

    private void drawShapeAndLabel(Graphics2D g2, CategoryDataset dataset,
            Rectangle2D dataArea, CategoryPlot plot, int row, int column,
            PlotOrientation orientation, double x1, double y1, double value) {
        Shape shape = createItemShape(row, column, orientation, x1, y1);

        if (getItemShapeVisible(row, column)) {
            fillShapeIfRequired(g2, row, column, shape);
            drawShapeOutlineIfRequired(g2, row, column, shape);
        }

        // draw the item label if there is one...
        if (isItemLabelVisible(row, column)) {
            drawItemLabelForOrientation(g2, dataset, row, column, 
                    orientation, x1, y1, value);
        }
    }

    private Shape createItemShape(int row, int column, 
            PlotOrientation orientation, double x1, double y1) {
        Shape shape = getItemShape(row, column);
        if (orientation == PlotOrientation.HORIZONTAL) {
            return ShapeUtilities.createTranslatedShape(shape, y1, x1);
        }
        else { // VERTICAL
            return ShapeUtilities.createTranslatedShape(shape, x1, y1);
        }
    }

    private void fillShapeIfRequired(Graphics2D g2, int row, int column, Shape shape) {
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

    private void drawShapeOutlineIfRequired(Graphics2D g2, int row, int column, Shape shape) {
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

    private void drawItemLabelForOrientation(Graphics2D g2, CategoryDataset dataset,
            int row, int column, PlotOrientation orientation, 
            double x, double y, double value) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, orientation, dataset, row, column, y, x, (value < 0.0));
        }
        else { // VERTICAL
            drawItemLabel(g2, orientation, dataset, row, column, x, y, (value < 0.0));
        }
    }