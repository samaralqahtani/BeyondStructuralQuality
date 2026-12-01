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

    Shape entityArea = null;
    EntityCollection entities = state.getEntityCollection();

    double y1 = calculateYValue(dataset, row, column, state);
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());

    double xx1 = calculateXValue(domainAxis, column, dataArea, plot);

    double y0 = calculatePreviousYValue(dataset, row, column, state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());

    double xx0 = calculateXStart(domainAxis, column, dataArea, plot);

    double y2 = calculateNextYValue(dataset, row, column, state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), state.getVisibleSeriesArray());

    double xx2 = calculateXEnd(domainAxis, column, dataArea, plot);

    double xxLeft = xx0;
    double xxRight = xx2;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = createLeftPolygon(y1, y0, xx1, xxLeft, rangeAxis, dataArea, edge1, stack1, adjStackLeft, stackLeft);
    GeneralPath right = createRightPolygon(y1, y2, xx1, xxRight, rangeAxis, dataArea, edge1, stack1, adjStackRight, stackRight);

    if (pass == 0) {
        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);

        if (entities != null) {
            GeneralPath gp = new GeneralPath(left);
            gp.append(right, false);
            entityArea = gp;
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1), y1 < 0.0);
    }
}