protected void drawHorizontalItem(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  CategoryDataset dataset,
                                  int row,
                                  int column) {

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = adjustValueBasedOnClip(dataValue.doubleValue());
    if (value == 0.0) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double[] transX = calculateTransX(rangeAxis, dataArea, edge, value);
    double[] rectValues = calculateRectValues(domainAxis, column, dataArea, plot, state, transX);

    Rectangle2D bar = createBar(rectValues, row, state.getBarWidth());
    Paint itemPaint = getItemPaint(row, column);
    itemPaint = transformGradientPaint(itemPaint, bar);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, bar, row, column, state);
    drawItemLabel(g2, dataset, row, column, plot, bar, transX);
    addItemEntity(state, dataset, row, column, bar);
}

private double adjustValueBasedOnClip(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) {
            return 0.0;
        }
        base = uclip;
        if (value <= lclip) {
            value = lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            value = uclip;
        } else {
            if (value <= lclip) {
                value = lclip;
            }
        }
    } else {
        if (value <= lclip) {
            return 0.0;
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }
    return value;
}

private double[] calculateTransX(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double value) {
    double base = 0.0;
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    return new double[]{transX1, transX2};
}

private double[] calculateRectValues(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, double[] transX) {
    double rectX = Math.min(transX[0], transX[1]);
    double rectWidth = Math.abs(transX[1] - transX[0]);
    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
    return new double[]{rectX, rectWidth, rectY};
}

private Rectangle2D createBar(double[] rectValues, int row, double barWidth) {
    double shift = calculateShift(getRowCount());
    double rectHeight = calculateRectHeight(barWidth, getSeriesBarWidth(row));
    double rectY = rectValues[2] + (1 - getSeriesBarWidth(row)) * barWidth / 2.0;
    return new Rectangle2D.Double(rectValues[0], (rectY + ((getRowCount() - 1 - row) * shift)), rectValues[1], (rectHeight - (getRowCount() - 1 - row) * shift * 2));
}

private double calculateShift(int seriesCount) {
    return seriesCount > 1 ? 0.20 / (seriesCount - 1) : 0.0;
}

private double calculateRectHeight(double barWidth, double seriesBarWidth) {
    double widthFactor = !Double.isNaN(seriesBarWidth) ? seriesBarWidth : 1.0;
    return widthFactor * barWidth;
}

private Paint transformGradientPaint(Paint itemPaint, Rectangle2D bar) {
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    return itemPaint;
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column, CategoryItemRendererState state) {
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double[] transX) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX[0] > transX[1]));
    }
}

private void addItemEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}