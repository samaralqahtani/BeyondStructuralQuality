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

    if (!isSeriesVisible(row)) {
        return;
    }

    Shape entityArea;
    EntityCollection entities = state.getEntityCollection();

    double y1 = calculateY1(dataset, row, column, state);
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());

    double xx1 = calculateXx1(domainAxis, column, getColumnCount(), dataArea, plot);

    double y0 = calculateY0(dataset, row, column, state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());

    double xx0 = calculateXx0(domainAxis, column, getColumnCount(), dataArea, plot);

    int itemCount = dataset.getColumnCount();
    double y2 = calculateY2(dataset, row, column, itemCount, state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());

    double xx2 = calculateXx2(domainAxis, column, getColumnCount(), dataArea, plot);

    double xxLeft = xx0;
    double xxRight = xx2;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (y1 >= 0.0) {  // handle positive value
        handlePositiveValue(g2, rangeAxis, dataArea, edge1, y1, stack1, xx1, y0, stackLeft, xxLeft, left, y2, stackRight, xxRight, right);
    } else {  // handle negative value
        handleNegativeValue(g2, rangeAxis, dataArea, edge1, y1, stack1, xx1, y0, stackLeft, xxLeft, left, y2, stackRight, xxRight, right);
    }

    if (pass == 0) {
        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);

        if (entities != null) {
            entityArea = createEntityArea(left, right);
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, (float) rangeAxis.valueToJava2D(y1, dataArea, edge1), y1 < 0.0);
    }
}

private double calculateY1(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, column);
    if (n == null) {
        return 0.0;
    }
    double y1 = n.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
        y1 = y1 / total;
    }
    return y1;
}

private double calculateXx1(CategoryAxis domainAxis, int column, int columnCount, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryMiddle(column, columnCount, dataArea, plot.getDomainAxisEdge());
}

private double calculateY0(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, Math.max(column - 1, 0));
    if (n == null) {
        return 0.0;
    }
    double y0 = n.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, Math.max(column - 1, 0), state.getVisibleSeriesArray());
        y0 = y0 / total;
    }
    return y0;
}

private double calculateXx0(CategoryAxis domainAxis, int column, int columnCount, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryStart(column, columnCount, dataArea, plot.getDomainAxisEdge());
}

private double calculateY2(CategoryDataset dataset, int row, int column, int itemCount, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, Math.min(column + 1, itemCount - 1));
    if (n == null) {
        return 0.0;
    }
    double y2 = n.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());
        y2 = y2 / total;
    }
    return y2;
}

private double calculateXx2(CategoryAxis domainAxis, int column, int columnCount, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryEnd(column, columnCount, dataArea, plot.getDomainAxisEdge());
}

private Shape createEntityArea(GeneralPath left, GeneralPath right) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    return entityArea;
}