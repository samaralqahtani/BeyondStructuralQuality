public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Calculate Y values
    double value0;
    double value1;
    if (this.useYInterval) {
        value0 = intervalDataset.getStartYValue(series, item);
        value1 = intervalDataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = intervalDataset.getYValue(series, item);
    }
    
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return;
    }
    
    if (!isYRangeValid(rangeAxis, value0, value1)) {
        return;
    }

    // Translate Y values to Java2D coordinates
    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    // Calculate X values
    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return;
    }
    
    if (!isXRangeValid(domainAxis, startX, endX)) {
        return;
    }

    // Apply bar alignment factor if needed
    applyBarAlignment(intervalDataset, series, item, startX, endX);

    // Translate X values to Java2D coordinates
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, location);

    // Calculate bar dimensions
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    // Create the bar rectangle based on plot orientation
    Rectangle2D bar = createBarRectangle(dataArea, bottom, top, left, translatedWidth, 
                                       plot.getOrientation());

    // Determine bar base edge and paint the bar
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), value1, 
                                           rangeAxis.isInverted());
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
                                      !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    // Draw item label if visible
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value1 < 0.0);
    }

    // Update crosshair values
    updateCrosshair(dataset, domainAxis, rangeAxis, plot, crosshairState, 
                   startX, endX, series, item, dataArea, location);

    // Add entity for interactivity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isYRangeValid(ValueAxis rangeAxis, double value0, double value1) {
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private boolean isXRangeValid(ValueAxis domainAxis, double startX, double endX) {
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private void applyBarAlignment(IntervalXYDataset dataset, int series, int item, 
                              double startX, double endX) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
}

private Rectangle2D createBarRectangle(Rectangle2D dataArea, double bottom, double top, 
                                     double left, double width, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double value1, 
                                     boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((value1 > 0.0 && inverted) || (value1 <= 0.0 && !inverted)) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if ((value1 > 0.0 && !inverted) || (value1 <= 0.0 && inverted)) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private void updateCrosshair(XYDataset dataset, ValueAxis domainAxis, ValueAxis rangeAxis,
                           XYPlot plot, CrosshairState crosshairState, 
                           double startX, double endX, int series, int item,
                           Rectangle2D dataArea, RectangleEdge location) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, 
                         transX1, transY1, plot.getOrientation());
}