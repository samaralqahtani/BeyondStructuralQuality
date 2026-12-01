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

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Rectangle2D adjusted = adjustRectangle(dataArea);
    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis, state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    double[] transL = calculateTransL(barL0L1, adjusted, plot, rangeAxis);
    Rectangle2D bar = drawBar(orientation, transL, barW0, state);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    double[] x = calculateX(bar);
    double[] y = calculateY(bar);

    draw3DBar(g2, itemPaint, barLength, x, y);
    drawBarOutline(g2, row, column, bar, bar3dRight, bar3dTop);
    drawItemLabel(g2, dataset, row, column, plot, bar, value);
    addItemEntity(state, dataset, row, column, x, y);
}

private Rectangle2D adjustRectangle(Rectangle2D dataArea) {
    return new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());
}

private double[] calculateTransL(double[] barL0L1, Rectangle2D adjusted, CategoryPlot plot, ValueAxis rangeAxis) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    return new double[]{Math.min(transL0, transL1), Math.abs(transL1 - transL0)};
}

private Rectangle2D drawBar(PlotOrientation orientation, double[] transL, double barW0, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(transL[0], barW0, transL[1], state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, transL[0], state.getBarWidth(), transL[1]);
    }
}

private double[] calculateX(Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();
    return new double[]{x0, x1, x2, x3};
}

private double[] calculateY(Rectangle2D bar) {
    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();
    return new double[]{y0, y1, y2, y3};
}

private void draw3DBar(Graphics2D g2, Paint itemPaint, double barLength, double[] x, double[] y) {
    if (barLength > 0.0) {
        GeneralPath bar3dRight = create3DBarRight(x, y);
        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(bar3dRight);
    }

    GeneralPath bar3dTop = create3DBarTop(x, y);
    g2.fill(bar3dTop);
}

private GeneralPath create3DBarRight(double[] x, double[] y) {
    GeneralPath bar3dRight = new GeneralPath();
    bar3dRight.moveTo((float) x[2], (float) y[3]);
    bar3dRight.lineTo((float) x[2], (float) y[1]);
    bar3dRight.lineTo((float) x[3], (float) y[0]);
    bar3dRight.lineTo((float) x[3], (float) y[2]);
    bar3dRight.closePath();
    return bar3dRight;
}

private GeneralPath create3DBarTop(double[] x, double[] y) {
    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x[0], (float) y[1]);
    bar3dTop.lineTo((float) x[1], (float) y[0]);
    bar3dTop.lineTo((float) x[3], (float) y[0]);
    bar3dTop.lineTo((float) x[2], (float) y[1]);
    bar3dTop.closePath();
    return bar3dTop;
}

private void drawBarOutline(Graphics2D g2, int row, int column, Rectangle2D bar, GeneralPath bar3dRight, GeneralPath bar3dTop) {
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
        if (bar3dRight != null) {
            g2.draw(bar3dRight);
        }
        if (bar3dTop != null) {
            g2.draw(bar3dTop);
        }
    }
}

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double[] x, double[] y) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath barOutline = createBarOutline(x, y);
        addItemEntity(entities, dataset, row, column, barOutline);
    }
}

private GeneralPath createBarOutline(double[] x, double[] y) {
    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) x[0], (float) y[3]);
    barOutline.lineTo((float) x[0], (float) y[1]);
    barOutline.lineTo((float) x[1], (float) y[0]);
    barOutline.lineTo((float) x[3], (float) y[0]);
    barOutline.lineTo((float) x[3], (float) y[2]);
    barOutline.lineTo((float) x[2], (float) y[3]);
    barOutline.closePath();
    return barOutline;
}