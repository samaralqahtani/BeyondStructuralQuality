public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    if (!isItemVisible(row, column, dataset)) {
        return;
    }

    if (!(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    int visibleRowCount = state.getVisibleSeriesCount();

    StatisticalCategoryDataset statDataset = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateX1(domainAxis, dataArea, plot, dataset, column, visibleRow, visibleRowCount);
    double y1 = rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());

    drawStandardDeviationLines(g2, statDataset, row, column, pass, orientation, x1, y1, plot, rangeAxis, dataArea);

    Shape hotspot = null;
    if (pass == 1 && getItemShapeVisible(row, column)) {
        hotspot = drawShapes(g2, row, column, orientation, x1, y1, dataset);
    }

    drawItemLine(g2, statDataset, row, column, pass, orientation, x1, y1, plot, rangeAxis, domainAxis, dataArea, visibleRow, visibleRowCount);

    if (pass == 1) {
        addEntityToCollection(state, hotspot, dataset, row, column, x1, y1);
    }
}

private boolean isItemVisible(int row, int column, CategoryDataset dataset) {
    return getItemVisible(row, column) && dataset != null;
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
    return getUseSeriesOffset() ?
            domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge()) :
            domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawStandardDeviationLines(Graphics2D g2, StatisticalCategoryDataset statDataset, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (pass == 1 && sdv != null) {
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        double valueDelta = sdv.doubleValue();
        double highVal = calculateHighVal(rangeAxis, dataArea, yAxisLocation, meanValue, valueDelta);
        double lowVal = calculateLowVal(rangeAxis, dataArea, yAxisLocation, meanValue, valueDelta);

        setPaintAndStroke(g2, row, column);

        Line2D line = new Line2D.Double();
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawHorizontalLines(g2, x1, highVal, lowVal, line);
        } else {
            drawVerticalLines(g2, x1, highVal, lowVal, line);
        }
    }
}

private double calculateHighVal(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge yAxisLocation, Number meanValue, double valueDelta) {
    return (meanValue.doubleValue() + valueDelta) > rangeAxis.getRange().getUpperBound() ?
            rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), dataArea, yAxisLocation) :
            rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, yAxisLocation);
}

private double calculateLowVal(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge yAxisLocation, Number meanValue, double valueDelta) {
    return (meanValue.doubleValue() + valueDelta) < rangeAxis.getRange().getLowerBound() ?
            rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), dataArea, yAxisLocation) :
            rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, yAxisLocation);
}

private void setPaintAndStroke(Graphics2D g2, int row, int column) {
    if (this.errorIndicatorPaint != null) {
        g2.setPaint(this.errorIndicatorPaint);
    } else {
        g2.setPaint(getItemPaint(row, column));
    }
    if (this.errorIndicatorStroke != null) {
        g2.setStroke(this.errorIndicatorStroke);
    } else {
        g2.setStroke(getItemOutlineStroke(row, column));
    }
}

private void drawHorizontalLines(Graphics2D g2, double x1, double highVal, double lowVal, Line2D line) {
    line.setLine(lowVal, x1, highVal, x1);
    g2.draw(line);
    line.setLine(lowVal, x1 - 5.0d, lowVal, x1 + 5.0d);
    g2.draw(line);
    line.setLine(highVal, x1 - 5.0d, highVal, x1 + 5.0d);
    g2.draw(line);
}

private void drawVerticalLines(Graphics2D g2, double x1, double highVal, double lowVal, Line2D line) {
    line.setLine(x1, lowVal, x1, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, highVal, x1 + 5.0d, highVal);
    g2.draw(line);
    line.setLine(x1 - 5.0d, lowVal, x1 + 5.0d, lowVal);
    g2.draw(line);
}

private Shape drawShapes(Graphics2D g2, int row, int column, PlotOrientation orientation, double x1, double y1, CategoryDataset dataset) {
    Shape shape = getItemShape(row, column);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y1, x1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, x1, y1);
    }

    if (getItemShapeFilled(row, column)) {
        if (getUseFillPaint()) {
            g2.setPaint(getItemFillPaint(row, column));
        } else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.fill(shape);
    }
    if (getDrawOutlines()) {
        if (getUseOutlinePaint()) {
            g2.setPaint(getItemOutlinePaint(row, column));
        } else {
            g2.setPaint(getItemPaint(row, column));
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
    if (isItemLabelVisible(row, column)) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            drawItemLabel(g2, orientation, dataset, row, column, y1, x1, (meanValue.doubleValue() < 0.0));
        } else if (orientation == PlotOrientation.VERTICAL) {
            drawItemLabel(g2, orientation, dataset, row, column, x1, y1, (meanValue.doubleValue() < 0.0));
        }
    }

    return shape;
}

private void drawItemLine(Graphics2D g2, StatisticalCategoryDataset statDataset, int row, int column, int pass, PlotOrientation orientation, double x1, double y1, CategoryPlot plot, ValueAxis rangeAxis, CategoryAxis domainAxis, Rectangle2D dataArea, int visibleRow, int visibleRowCount) {
    if (pass == 0 && getItemLineVisible(row, column)) {
        if (column != 0) {
            Number previousValue = statDataset.getValue(row, column - 1);
            if (previousValue != null) {
                double previous = previousValue.doubleValue();
                double x0 = calculateX0(domainAxis, dataArea, plot, statDataset, column, visibleRow, visibleRowCount);
                double y0 = rangeAxis.valueToJava2D(previous, dataArea, plot.getRangeAxisEdge());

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
}

private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, StatisticalCategoryDataset statDataset, int column, int visibleRow, int visibleRowCount) {
    return getUseSeriesOffset() ?
            domainAxis.getCategorySeriesMiddle(column - 1, statDataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge()) :
            domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void addEntityToCollection(CategoryItemRendererState state, Shape hotspot, CategoryDataset dataset, int row, int column, double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x1, y1);
    }
}