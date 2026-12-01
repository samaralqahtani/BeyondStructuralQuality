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

    if (!getItemVisible(row, column)) {
        return;
    }

    if (!(dataset instanceof StatisticalCategoryDataset)) {
        super.drawItem(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column, pass);
        return;
    }

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    StatisticalCategoryDataset statisticalDataset
            = (StatisticalCategoryDataset) dataset;
    Number meanValue = statisticalDataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double mean = meanValue.doubleValue();
    double x1 = calculateCategoryPosition(
            domainAxis, dataset, dataArea, plot, column, visibleRow,
            state.getVisibleSeriesCount());
    double y1 = rangeAxis.valueToJava2D(
            mean, dataArea, plot.getRangeAxisEdge());

    if (pass == 1) {
        drawErrorIndicator(g2, dataArea, plot, rangeAxis,
                statisticalDataset, row, column, orientation, x1, mean);

        Shape hotspot = drawItemShape(g2, dataset, row, column,
                orientation, x1, y1, mean);
        addItemEntity(state, hotspot, dataset, row, column, x1, y1);
    }
    else if (pass == 0 && getItemLineVisible(row, column)) {
        drawConnectingLine(g2, dataArea, plot, domainAxis, rangeAxis,
                statisticalDataset, row, column, visibleRow,
                state.getVisibleSeriesCount(), orientation, x1, y1);
    }
}

private double calculateCategoryPosition(CategoryAxis domainAxis,
                                         CategoryDataset dataset,
                                         Rectangle2D dataArea,
                                         CategoryPlot plot,
                                         int column,
                                         int visibleRow,
                                         int visibleRowCount) {
    if (getUseSeriesOffset()) {
        return domainAxis.getCategorySeriesMiddle(
                column, dataset.getColumnCount(), visibleRow,
                visibleRowCount, getItemMargin(), dataArea,
                plot.getDomainAxisEdge());
    }

    return domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private void drawErrorIndicator(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                PlotOrientation orientation,
                                double categoryPosition,
                                double mean) {

    Number deviationValue = dataset.getStdDevValue(row, column);
    if (deviationValue == null) {
        return;
    }

    double deviation = deviationValue.doubleValue();
    Range range = rangeAxis.getRange();
    double high = Math.min(mean + deviation, range.getUpperBound());
    double low = Math.max(mean - deviation, range.getLowerBound());
    RectangleEdge axisEdge = plot.getRangeAxisEdge();

    double highJava2D = rangeAxis.valueToJava2D(
            high, dataArea, axisEdge);
    double lowJava2D = rangeAxis.valueToJava2D(
            low, dataArea, axisEdge);

    setErrorIndicatorStyle(g2, row, column);
    drawErrorIndicatorLines(g2, orientation, categoryPosition,
            lowJava2D, highJava2D);
}

private void setErrorIndicatorStyle(Graphics2D g2,
                                    int row,
                                    int column) {
    Paint paint = this.errorIndicatorPaint;
    if (paint == null) {
        paint = getItemPaint(row, column);
    }
    g2.setPaint(paint);

    Stroke stroke = this.errorIndicatorStroke;
    if (stroke == null) {
        stroke = getItemOutlineStroke(row, column);
    }
    g2.setStroke(stroke);
}

private void drawErrorIndicatorLines(Graphics2D g2,
                                     PlotOrientation orientation,
                                     double categoryPosition,
                                     double low,
                                     double high) {
    double capSize = 5.0d;
    Line2D line = new Line2D.Double();

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(low, categoryPosition, high, categoryPosition);
        g2.draw(line);
        line.setLine(low, categoryPosition - capSize,
                low, categoryPosition + capSize);
        g2.draw(line);
        line.setLine(high, categoryPosition - capSize,
                high, categoryPosition + capSize);
        g2.draw(line);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        line.setLine(categoryPosition, low, categoryPosition, high);
        g2.draw(line);
        line.setLine(categoryPosition - capSize, high,
                categoryPosition + capSize, high);
        g2.draw(line);
        line.setLine(categoryPosition - capSize, low,
                categoryPosition + capSize, low);
        g2.draw(line);
    }
}

private Shape drawItemShape(Graphics2D g2,
                            CategoryDataset dataset,
                            int row,
                            int column,
                            PlotOrientation orientation,
                            double x,
                            double y,
                            double value) {
    if (!getItemShapeVisible(row, column)) {
        return null;
    }

    Shape shape = createTranslatedItemShape(
            row, column, orientation, x, y);

    if (getItemShapeFilled(row, column)) {
        setItemFillPaint(g2, row, column);
        g2.fill(shape);
    }

    if (getDrawOutlines()) {
        setItemOutlineStyle(g2, row, column);
        g2.draw(shape);
    }

    drawVisibleItemLabel(g2, orientation, dataset, row, column,
            x, y, value);
    return shape;
}

private Shape createTranslatedItemShape(int row,
                                        int column,
                                        PlotOrientation orientation,
                                        double x,
                                        double y) {
    Shape shape = getItemShape(row, column);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    }
    return shape;
}

private void setItemFillPaint(Graphics2D g2, int row, int column) {
    if (getUseFillPaint()) {
        g2.setPaint(getItemFillPaint(row, column));
    }
    else {
        g2.setPaint(getItemPaint(row, column));
    }
}

private void setItemOutlineStyle(Graphics2D g2, int row, int column) {
    if (getUseOutlinePaint()) {
        g2.setPaint(getItemOutlinePaint(row, column));
    }
    else {
        g2.setPaint(getItemPaint(row, column));
    }
    g2.setStroke(getItemOutlineStroke(row, column));
}

private void drawVisibleItemLabel(Graphics2D g2,
                                  PlotOrientation orientation,
                                  CategoryDataset dataset,
                                  int row,
                                  int column,
                                  double x,
                                  double y,
                                  double value) {
    if (!isItemLabelVisible(row, column)) {
        return;
    }

    boolean negative = value < 0.0d;
    if (orientation == PlotOrientation.HORIZONTAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                y, x, negative);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        drawItemLabel(g2, orientation, dataset, row, column,
                x, y, negative);
    }
}

private void drawConnectingLine(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                int visibleRow,
                                int visibleRowCount,
                                PlotOrientation orientation,
                                double x1,
                                double y1) {
    if (column == 0) {
        return;
    }

    Number previousValue = dataset.getValue(row, column - 1);
    if (previousValue == null) {
        return;
    }

    double x0 = calculateCategoryPosition(
            domainAxis, dataset, dataArea, plot, column - 1,
            visibleRow, visibleRowCount);
    double y0 = rangeAxis.valueToJava2D(
            previousValue.doubleValue(), dataArea,
            plot.getRangeAxisEdge());

    Line2D line = createConnectingLine(orientation, x0, y0, x1, y1);
    if (line == null) {
        return;
    }

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));
    g2.draw(line);
}

private Line2D createConnectingLine(PlotOrientation orientation,
                                    double x0,
                                    double y0,
                                    double x1,
                                    double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Line2D.Double(x0, y0, x1, y1);
    }
    return null;
}

private void addItemEntity(CategoryItemRendererState state,
                           Shape hotspot,
                           CategoryDataset dataset,
                           int row,
                           int column,
                           double x,
                           double y) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, row, column, x, y);
    }
}