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

    boolean itemVisible = getItemVisible(series, item);

    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);

    // get the data point...
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        itemVisible = false;
    }

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

    if (getPlotLines()) {
        drawLine(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset,
                 series, item, orientation, transX1, transY1, x1, y1);
    }

    // we needed to get this far even for invisible items, to ensure that
    // seriesPath updates happened, but now there is nothing more we need
    // to do for non-visible items...
    if (!itemVisible) {
        return;
    }

    entityArea = drawShapesAndImages(g2, plot, dataset, series, item,
                                     orientation, transX1, transY1, dataArea);

    double xx = transX1;
    double yy = transY1;
    if (orientation == PlotOrientation.HORIZONTAL) {
        xx = transY1;
        yy = transX1;
    }

    // draw the item label if there is one...
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, xx, yy,
                      (y1 < 0.0));
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
                          rangeAxisIndex, transX1, transY1, orientation);

    // add an entity for the item...
    if (entities != null && isPointInRect(dataArea, xx, yy)) {
        addEntity(entities, entityArea, dataset, series, item, xx, yy);
    }
}

private void drawLine(Graphics2D g2,
                      XYItemRendererState state,
                      Rectangle2D dataArea,
                      XYPlot plot,
                      ValueAxis domainAxis,
                      ValueAxis rangeAxis,
                      XYDataset dataset,
                      int series,
                      int item,
                      PlotOrientation orientation,
                      double transX1,
                      double transY1,
                      double x1,
                      double y1) {
    
    if (this.drawSeriesLineAsPath) {
        drawSeriesLineAsPath(g2, state, dataArea, plot, dataset, series, item,
                           orientation, transX1, transY1);
    } else if (item != 0) {
        drawRegularLine(g2, state, dataArea, plot, domainAxis, rangeAxis,
                       dataset, series, item, orientation, x1, y1);
    }
}

private void drawSeriesLineAsPath(Graphics2D g2,
                                  XYItemRendererState state,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  XYDataset dataset,
                                  int series,
                                  int item,
                                  PlotOrientation orientation,
                                  double transX1,
                                  double transY1) {
    
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        // we are starting a new series path
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    // update path to reflect latest point
    if (!Double.isNaN(transX1) && !Double.isNaN(transY1)) {
        float x = (float) transX1;
        float y = (float) transY1;
        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) transY1;
            y = (float) transX1;
        }
        if (s.isLastPointGood()) {
            // TODO: check threshold
            s.seriesPath.lineTo(x, y);
        } else {
            s.seriesPath.moveTo(x, y);
        }
        s.setLastPointGood(true);
    } else {
        s.setLastPointGood(false);
    }
    
    if (item == dataset.getItemCount(series) - 1) {
        if (s.seriesIndex == series) {
            // draw path
            g2.setStroke(lookupSeriesStroke(series));
            g2.setPaint(lookupSeriesPaint(series));
            g2.draw(s.seriesPath);
        }
    }
}

private void drawRegularLine(Graphics2D g2,
                              XYItemRendererState state,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              XYDataset dataset,
                              int series,
                              int item,
                              PlotOrientation orientation,
                              double x1,
                              double y1) {
    
    // get the previous data point...
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    if (!Double.isNaN(x0) && !Double.isNaN(y0)) {
        boolean drawLine = shouldDrawLine(dataset, series, x0, x1);
        if (drawLine) {
            drawLineSegment(g2, state, dataArea, domainAxis, rangeAxis,
                           plot, orientation, x0, y0, x1, y1);
        }
    }
}

private boolean shouldDrawLine(XYDataset dataset, int series, double x0, double x1) {
    if (!getPlotDiscontinuous()) {
        return true;
    }
    
    // only draw a line if the gap between the current and
    // previous data point is within the threshold
    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);
    
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    } else {
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * getGapThreshold());
    }
}

private void drawLineSegment(Graphics2D g2,
                             XYItemRendererState state,
                             Rectangle2D dataArea,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYPlot plot,
                             PlotOrientation orientation,
                             double x0, double y0, double x1, double y1) {
    
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, yAxisLocation);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

    // only draw if we have good values
    if (Double.isNaN(transX0) || Double.isNaN(transY0)
        || Double.isNaN(transX1) || Double.isNaN(transY1)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.workingLine.setLine(transY0, transX0, transY1, transX1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        state.workingLine.setLine(transX0, transY0, transX1, transY1);
    }

    if (state.workingLine.intersects(dataArea)) {
        g2.draw(state.workingLine);
    }
}

private Shape drawShapesAndImages(Graphics2D g2,
                                  XYPlot plot,
                                  XYDataset dataset,
                                  int series,
                                  int item,
                                  PlotOrientation orientation,
                                  double transX1,
                                  double transY1,
                                  Rectangle2D dataArea) {
    
    Shape entityArea = null;
    
    if (getBaseShapesVisible()) {
        entityArea = drawShape(g2, dataset, series, item, orientation, 
                              transX1, transY1, dataArea);
    }

    if (getPlotImages()) {
        entityArea = drawImage(g2, plot, dataset, series, item, 
                              transX1, transY1);
    }
    
    return entityArea;
}

private Shape drawShape(Graphics2D g2,
                        XYDataset dataset,
                        int series,
                        int item,
                        PlotOrientation orientation,
                        double transX1,
                        double transY1,
                        Rectangle2D dataArea) {
    
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
    }
    
    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    }
    
    return shape;
}

private Shape drawImage(Graphics2D g2,
                         XYPlot plot,
                         XYDataset dataset,
                         int series,
                         int item,
                         double transX1,
                         double transY1) {
    
    Image image = getImage(plot, series, item, transX1, transY1);
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, transX1,
                                       transY1, image);
        g2.drawImage(image, (int) (transX1 - hotspot.getX()),
                     (int) (transY1 - hotspot.getY()), null);
        return new Rectangle2D.Double(transX1 - hotspot.getX(),
                                      transY1 - hotspot.getY(), 
                                      image.getWidth(null),
                                      image.getHeight(null));
    }
    
    return null;
}