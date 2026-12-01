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
    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, barLength, state);
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // Draw 3D effects
    draw3DEffects(g2, bar, itemPaint);

    // Draw bar outline
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutlines(g2, bar);
    }

    // Draw item labels
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }

    // Add item entity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar);
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                      double barW0, double barL0, 
                                      double barLength, 
                                      CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void draw3DEffects(Graphics2D g2, Rectangle2D bar, Paint itemPaint) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    double barLength = bar.getHeight();
    if (bar.getWidth() > bar.getHeight()) {
        barLength = bar.getWidth();
    }

    GeneralPath bar3dRight = null;
    GeneralPath bar3dTop = null;
    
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

    bar3dTop = new GeneralPath();
    bar3dTop.moveTo((float) x0, (float) y1);
    bar3dTop.lineTo((float) x1, (float) y0);
    bar3dTop.lineTo((float) x3, (float) y0);
    bar3dTop.lineTo((float) x2, (float) y1);
    bar3dTop.closePath();
    g2.fill(bar3dTop);
}

private void drawBarOutlines(Graphics2D g2, Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    g2.setStroke(getItemOutlineStroke(0, 0));
    g2.setPaint(getItemOutlinePaint(0, 0));
    g2.draw(bar);

    // Right side outline
    GeneralPath rightOutline = new GeneralPath();
    rightOutline.moveTo((float) x2, (float) y3);
    rightOutline.lineTo((float) x2, (float) y1);
    rightOutline.lineTo((float) x3, (float) y0);
    rightOutline.lineTo((float) x3, (float) y2);
    rightOutline.closePath();
    g2.draw(rightOutline);

    // Top side outline
    GeneralPath topOutline = new GeneralPath();
    topOutline.moveTo((float) x0, (float) y1);
    topOutline.lineTo((float) x1, (float) y0);
    topOutline.lineTo((float) x3, (float) y0);
    topOutline.lineTo((float) x2, (float) y1);
    topOutline.closePath();
    g2.draw(topOutline);

    // Front outline
    GeneralPath frontOutline = new GeneralPath();
    frontOutline.moveTo((float) x0, (float) y3);
    frontOutline.lineTo((float) x0, (float) y1);
    frontOutline.lineTo((float) x2, (float) y1);
    frontOutline.lineTo((float) x2, (float) y3);
    frontOutline.closePath();
    g2.draw(frontOutline);
}

private void addEntity(EntityCollection entities, Rectangle2D bar) {
    double x0 = bar.getMinX();
    double x1 = x0 + getXOffset();
    double x2 = bar.getMaxX();
    double x3 = x2 + getXOffset();

    double y0 = bar.getMinY() - getYOffset();
    double y1 = bar.getMinY();
    double y2 = bar.getMaxY() - getYOffset();
    double y3 = bar.getMaxY();

    GeneralPath barOutline = new GeneralPath();
    barOutline.moveTo((float) x0, (float) y3);
    barOutline.lineTo((float) x0, (float) y1);
    barOutline.lineTo((float) x1, (float) y0);
    barOutline.lineTo((float) x3, (float) y0);
    barOutline.lineTo((float) x3, (float) y2);
    barOutline.lineTo((float) x2, (float) y3);
    barOutline.closePath();
    
    // Note: This would need the dataset, row, column parameters to be passed
    // addItemEntity(entities, dataset, row, column, barOutline);
}