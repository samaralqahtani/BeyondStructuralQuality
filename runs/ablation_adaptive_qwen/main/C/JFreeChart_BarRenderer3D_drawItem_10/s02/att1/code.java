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
    drawOutlines(g2, row, column, bar, bar3dRight, bar3dTop, state);

    // Draw labels
    drawLabels(g2, dataset, row, column, plot, bar, value);

    // Add entity
    addEntity(state, dataset, row, column, coordinates);
}

private Rectangle2D createBar(PlotOrientation orientation, double barL0, 
                             double barW0, double barLength, 
                             CategoryItemRendererState state) {
    Rectangle2D bar;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(barL0, barW0, barLength,
                state.getBarWidth());
    }
    else {
        bar = new Rectangle2D.Double(barW0, barL0, state.getBarWidth(),
                barLength);
    }
    return bar;
}

private double[] calculate3DCoordinates(Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();
    
    return new double[]{x0, x1, x2, x3, y0, y1, y2, y3};
}

private GeneralPath draw3DRightFace(Graphics2D g2, double[] coords, Paint itemPaint, double barLength) {
    double x2 = coords[2];
    double x3 = coords[3];
    double y0 = coords[4];
    double y1 = coords[5];
    double y2 = coords[6];
    double y3 = coords[7];

    GeneralPath bar3dRight = null;
    if (barLength > 0.0) {
        bar3dRight = new GeneralPath();
        bar3dRight.moveTo((float) x2, (float) y3);
        bar3dRight.lineTo((float) x2, (float) y1);
        bar3dRight.lineTo((float) x3, (float) y0);
        bar3dRight.lineTo((float) x3, (float) y2);
        bar3dRight.closePath();

        if (itemPaint instanceof Color) {
            g2.setPaint(((Color) itemPaint).darker());
        }
        g2.fill(bar3dRight);
    }
    return bar3dRight;
}

private GeneralPath draw3DTopFace(Graphics2D g2, double[] coords, Paint itemPaint) {
    double x0 = coords[0];
    double x1 = coords[1];
    double x2 = coords[2];
    double x3 = coords[3];
    double y0 = coords[4];
    double y1 = coords[5];

    GeneralPath bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();
    g2.fill(bar3dTop);
    return bar3dTop;
}

private void drawOutlines(Graphics2D g2, int row, int column, 
                         Rectangle2D bar, GeneralPath bar3dRight, 
                         GeneralPath bar3dTop, CategoryItemRendererState state) {
    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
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

private void drawLabels(Graphics2D g2, CategoryDataset dataset, int row, int column,
                       CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator
        = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset,
                      int row, int column, double[] coordinates) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        double x0 = coordinates[0];
        double x1 = coordinates[1];
        double x2 = coordinates[2];
        double x3 = coordinates[3];
        double y0 = coordinates[4];
        double y1 = coordinates[5];
        double y2 = coordinates[6];
        double y3 = coordinates[7];

        GeneralPath barOutline = new GeneralPath();
        barOutline.moveTo((float) x0, (float) y3);
        barOutline.lineTo((float) x0, (float) y1);
        barOutline.lineTo((float) x1, (float) y0);
        barOutline.lineTo((float) x3, (float) y0);
        barOutline.lineTo((float) x3, (float) y2);
        barOutline.lineTo((float) x2, (float) y3);
        barOutline.closePath();
        addItemEntity(entities, dataset, row, column, barOutline);
    }
}