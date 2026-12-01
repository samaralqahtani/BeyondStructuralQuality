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

    // check the value we are plotting...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();

    Rectangle2D adjusted = new Rectangle2D.Double(dataArea.getX(),
            dataArea.getY() + getYOffset(),
            dataArea.getWidth() - getXOffset(),
            dataArea.getHeight() - getYOffset());

    PlotOrientation orientation = plot.getOrientation();

    double barW0 = calculateBarW0(plot, orientation, adjusted, domainAxis,
            state, row, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;  // the bar is not visible
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], adjusted, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], adjusted, edge);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);

    // draw the bar...
    Rectangle2D bar = createBar(orientation, barL0, barW0, barLength, state);
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // Draw 3D effects
    double[] coordinates = calculate3DCoordinates(bar);
    GeneralPath bar3dRight = draw3DRightFace(g2, coordinates, itemPaint, barLength);
    GeneralPath bar3dTop = draw3DTopFace(g2, coordinates, itemPaint);

    // Draw outlines
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawOutlines(g2, row, column, bar, bar3dRight, bar3dTop);
    }

    // Draw labels
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }

    // Add entity collection
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, coordinates, dataset, row, column);
    }
}

private Rectangle2D createBar(PlotOrientation orientation, double barL0, 
                             double barW0, double barLength, 
                             CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength,
                state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(),
                barLength);
    }
}

private double[] calculate3DCoordinates(Rectangle2D bar) {
    double[] coords = new double[8];
    coords[0] = bar.getMinX();          // x0
    coords[1] = bar.getMinX() + getXOffset();  // x1
    coords[2] = bar.getMaxX();          // x2
    coords[3] = bar.getMaxX() + getXOffset();  // x3
    coords[4] = bar.getMinY() - getYOffset();  // y0
    coords[5] = bar.getMinY();          // y1
    coords[6] = bar.getMaxY() - getYOffset();  // y2
    coords[7] = bar.getMaxY();         // y3
    return coords;
}

private GeneralPath draw3DRightFace(Graphics2D g2, double[] coords, 
                                   Paint itemPaint, double barLength) {
    GeneralPath bar3dRight = null;
    if (barLength > 0.0) {
        bar3dRight = new GeneralPath();
        bar3dRight.moveTo((float) coords[2], (float) coords[7]);
        bar3dRight.lineTo((float) coords[2], (float) coords[5]);
        bar3dRight.lineTo((float) coords[3], (float) coords[4]);
        bar3dRight.lineTo((float) coords[3], (float) coords[6]);
        bar3dRight.closePath();

        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(bar3dRight);
    }
    return bar3dRight;
}

private GeneralPath draw3DTopFace(Graphics2D g2, double[] coords, Paint itemPaint) {
    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) coords[0], (float) coords[5]);
    bar3dTop.lineTo((float) coords[1], (float) coords[4]);
    bar3dTop.lineTo((float) coords[3], (float) coords[4]);
    bar3dTop.lineTo((float) coords[2], (float) coords[5]);
    bar3dTop.closePath();
    g2.fill(bar3dTop);
    return bar3dTop;
}

private void drawOutlines(Graphics2D g2, int row, int column, 
                         Rectangle2D bar, GeneralPath bar3dRight, 
                         GeneralPath bar3dTop) {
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

private void addEntity(EntityCollection entities, double[] coords, 
                      CategoryDataset dataset, int row, int column) {
    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) coords[0], (float) coords[7]);
    barOutline.lineTo((float) coords[0], (float) coords[5]);
    barOutline.lineTo((float) coords[1], (float) coords[4]);
    barOutline.lineTo((float) coords[3], (float) coords[4]);
    barOutline.lineTo((float) coords[3], (float) coords[6]);
    barOutline.lineTo((float) coords[2], (float) coords[7]);
    barOutline.closePath();
    addItemEntity(entities, dataset, row, column, barOutline);
}