public void drawItem(Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis, CategoryDataset dataset, int row, int column, int pass) {
    if (!isItemVisible(row, column) || !(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column, pass);
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) return;

    StatisticalCategoryDataset statDataset = (StatisticalCategoryDataset) dataset;
    Number meanValue = statDataset.getMeanValue(row, column);
    if (meanValue == null) return;

    PlotOrientation orientation = plot.getOrientation();
    double x1 = calculateX1(domainAxis, dataArea, plot, dataset, column, visibleRow, state.getVisibleSeriesCount());
    double y1 = calculateY1(rangeAxis, dataArea, plot, meanValue);

    if (pass == 1) {
        drawStandardDeviationLines(g2, statDataset, row, column, x1, y1, orientation, plot, rangeAxis, dataArea);
        drawHotspot(g2, row, column, x1, y1, orientation, dataset, meanValue, state);
    }

    if (pass == 0) {
        drawItemLine(g2, statDataset, row, column, x1, y1, orientation, plot, domainAxis, rangeAxis, dataArea, state.getVisibleSeriesCount());
    }

    if (pass == 1) {
        addEntityToCollection(state, dataset, row, column, x1, y1);
    }
}

private double calculateX1(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
    return getUseSeriesOffset() ? domainAxis.getCategorySeriesMiddle(column, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge()) : domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateY1(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Number meanValue) {
    return rangeAxis.valueToJava2D(meanValue.doubleValue(), dataArea, plot.getRangeAxisEdge());
}

private void drawStandardDeviationLines(Graphics2D g2, StatisticalCategoryDataset statDataset, int row, int column, double x1, double y1, PlotOrientation orientation, CategoryPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea) {
    Number sdv = statDataset.getStdDevValue(row, column);
    if (sdv != null) {
        double highVal = calculateHighVal(rangeAxis, dataArea, plot, sdv, meanValue);
        double lowVal = calculateLowVal(rangeAxis, dataArea, plot, sdv, meanValue);
        setGraphicsProperties(g2, row, column);
        drawLines(g2, x1, highVal, lowVal, orientation);
    }
}

private double calculateHighVal(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Number sdv, Number meanValue) {
    double valueDelta = sdv.doubleValue();
    return (meanValue.doubleValue() + valueDelta) > rangeAxis.getRange().getUpperBound() ? rangeAxis.valueToJava2D(rangeAxis.getRange().getUpperBound(), dataArea, plot.getRangeAxisEdge()) : rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, dataArea, plot.getRangeAxisEdge());
}

private double calculateLowVal(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Number sdv, Number meanValue) {
    double valueDelta = sdv.doubleValue();
    return (meanValue.doubleValue() + valueDelta) < rangeAxis.getRange().getLowerBound() ? rangeAxis.valueToJava2D(rangeAxis.getRange().getLowerBound(), dataArea, plot.getRangeAxisEdge()) : rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, dataArea, plot.getRangeAxisEdge());
}

private void setGraphicsProperties(Graphics2D g2, int row, int column) {
    g2.setPaint(this.errorIndicatorPaint != null ? this.errorIndicatorPaint : getItemPaint(row, column));
    g2.setStroke(this.errorIndicatorStroke != null ? this.errorIndicatorStroke : getItemOutlineStroke(row, column));
}

private void drawLines(Graphics2D g2, double x1, double highVal, double lowVal, PlotOrientation orientation) {
    Line2D line = new Line2D.Double();
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawHorizontalLines(g2, x1, highVal, lowVal, line);
    } else {
        drawVerticalLines(g2, x1, highVal, lowVal, line);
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

private void drawHotspot(Graphics2D g2, int row, int column, double x1, double y1, PlotOrientation orientation, CategoryDataset dataset, Number meanValue, CategoryItemRendererState state) {
    if (getItemShapeVisible(row, column)) {
        Shape hotspot = createHotspotShape(row, column, x1, y1, orientation);
        fillAndDrawShape(g2, row, column, hotspot);
        drawItemLabelIfVisible(g2, row, column, x1, y1, orientation, dataset, meanValue);
    }
}

private Shape createHotspotShape(int row, int column, double x1, double y1, PlotOrientation orientation) {
    Shape shape = getItemShape(row, column);
    return orientation == PlotOrientation.HORIZONTAL ? ShapeUtilities.createTranslatedShape(shape, y1, x1) : ShapeUtilities.createTranslatedShape(shape, x1, y1);
}

private void fillAndDrawShape(Graphics2D g2, int row, int column, Shape shape) {
    if (getItemShapeFilled(row, column)) {
        g2.setPaint(getUseFillPaint() ? getItemFillPaint(row, column) : getItemPaint(row, column));
        g2.fill(shape);
    }
    if (getDrawOutlines()) {
        g2.setPaint(getUseOutlinePaint() ? getItemOutlinePaint(row, column) : getItemPaint(row, column));
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.draw(shape);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, int row, int column, double x1, double y1, PlotOrientation orientation, CategoryDataset dataset, Number meanValue) {
    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, orientation, dataset, row, column, x1, y1, (meanValue.doubleValue() < 0.0));
    }
}

private void drawItemLine(Graphics2D g2, StatisticalCategoryDataset statDataset, int row, int column, double x1, double y1, PlotOrientation orientation, CategoryPlot plot, CategoryAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, int visibleRowCount) {
    if (getItemLineVisible(row, column) && column != 0) {
        Number previousValue = statDataset.getValue(row, column - 1);
        if (previousValue != null) {
            double x0 = calculateX0(domainAxis, dataArea, plot, statDataset, column, row, visibleRowCount);
            double y0 = calculateY0(rangeAxis, dataArea, plot, previousValue);
            drawLine(g2, row, column, x1, y1, orientation, x0, y0);
        }
    }
}

private double calculateX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryDataset dataset, int column, int visibleRow, int visibleRowCount) {
    return getUseSeriesOffset() ? domainAxis.getCategorySeriesMiddle(column - 1, dataset.getColumnCount(), visibleRow, visibleRowCount, getItemMargin(), dataArea, plot.getDomainAxisEdge()) : domainAxis.getCategoryMiddle(column - 1, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateY0(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Number previousValue) {
    return rangeAxis.valueToJava2D(previousValue.doubleValue(), dataArea, plot.getRangeAxisEdge());
}

private void drawLine(Graphics2D g2, int row, int column, double x1, double y1, PlotOrientation orientation, double x0, double y0) {
    Line2D line = orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y0, x0, y1, x1) : new Line2D.Double(x0, y0, x1, y1);
    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private void addEntityToCollection(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double x1, double y1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, null, dataset, row, column, x1, y1);
    }
}