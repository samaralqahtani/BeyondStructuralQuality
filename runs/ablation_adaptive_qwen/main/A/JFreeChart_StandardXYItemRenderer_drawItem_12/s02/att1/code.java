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
    ItemDetails details = createItemDetails(dataset, series, item);

    // Setup for collecting optional entity info
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();

    configureGraphics(g2, series, item);
    transformCoordinates(details, domainAxis, rangeAxis, dataArea, plot);

    if (getPlotLines()) {
        drawLines(g2, state, dataset, series, item, details, orientation, dataArea, plot);
    }

    // Early return for invisible items after necessary path updates
    if (!itemVisible) {
        return;
    }

    Shape entityArea = null;
    
    if (getBaseShapesVisible()) {
        entityArea = drawShapes(g2, series, item, details, orientation, dataArea);
    }

    if (getPlotImages()) {
        entityArea = drawImages(g2, plot, series, item, details, entityArea);
    }

    double labelX = details.transX1;
    double labelY = details.transY1;
    if (orientation == PlotOrientation.HORIZONTAL) {
        labelX = details.transY1;
        labelY = details.transX1;
    }

    // Draw item label if visible
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, labelX, labelY, (details.y1 < 0.0));
    }

    updateCrosshairs(crosshairState, details, plot, domainAxis, rangeAxis, orientation);
    addEntities(entities, entityArea, dataset, series, item, details, orientation, dataArea);
}

// Helper methods to reduce complexity
private ItemDetails createItemDetails(XYDataset dataset, int series, int item) {
    ItemDetails details = new ItemDetails();
    details.x1 = dataset.getXValue(series, item);
    details.y1 = dataset.getYValue(series, item);
    return details;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void configureGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void transformCoordinates(ItemDetails details, ValueAxis domainAxis, 
                                  ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (Double.isNaN(details.x1) || Double.isNaN(details.y1)) {
        return;
    }

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    details.transX1 = domainAxis.valueToJava2D(details.x1, dataArea, xAxisLocation);
    details.transY1 = rangeAxis.valueToJava2D(details.y1, dataArea, yAxisLocation);
}

private void drawLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset,
                      int series, int item, ItemDetails details, PlotOrientation orientation,
                      Rectangle2D dataArea, XYPlot plot) {
    if (this.drawSeriesLineAsPath) {
        drawPathLines(g2, state, dataset, series, item, details, orientation);
    } else if (item != 0) {
        drawSegmentLines(g2, state, dataset, series, item, details, orientation, dataArea, plot);
    }
}

private void drawPathLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset,
                          int series, int item, ItemDetails details, PlotOrientation orientation) {
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    boolean pointValid = !Double.isNaN(details.transX1) && !Double.isNaN(details.transY1);
    if (pointValid) {
        float x = (float) details.transX1;
        float y = (float) details.transY1;
        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) details.transY1;
            y = (float) details.transX1;
        }
        
        if (s.isLastPointGood()) {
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
            g2.setStroke(lookupSeriesStroke(series));
            g2.setPaint(lookupSeriesPaint(series));
            g2.draw(s.seriesPath);
        }
    }
}

private void drawSegmentLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset,
                             int series, int item, ItemDetails details, PlotOrientation orientation,
                             Rectangle2D dataArea, XYPlot plot) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    
    if (Double.isNaN(x0) || Double.isNaN(y0)) {
        return;
    }

    if (shouldDrawLine(x0, details.x1, dataset, series, plot)) {
        ValueAxis domainAxis = plot.getDomainAxis();
        ValueAxis rangeAxis = plot.getRangeAxis();
        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea, yAxisLocation);

        if (Double.isNaN(transX0) || Double.isNaN(transY0) ||
            Double.isNaN(details.transX1) || Double.isNaN(details.transY1)) {
            return;
        }

        if (orientation == PlotOrientation.HORIZONTAL) {
            state.workingLine.setLine(transY0, transX0, details.transY1, details.transX1);
        } else if (orientation == PlotOrientation.VERTICAL) {
            state.workingLine.setLine(transX0, transY0, details.transX1, details.transY1);
        }

        if (state.workingLine.intersects(dataArea)) {
            g2.draw(state.workingLine);
        }
    }
}

private boolean shouldDrawLine(double x0, double x1, XYDataset dataset, int series, XYPlot plot) {
    if (!getPlotDiscontinuous()) {
        return true;
    }

    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);
    
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    } else {
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * getGapThreshold());
    }
}

private Shape drawShapes(Graphics2D g2, int series, int item, ItemDetails details,
                        PlotOrientation orientation, Rectangle2D dataArea) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, details.transY1, details.transX1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, details.transX1, details.transY1);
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

private Shape drawImages(Graphics2D g2, XYPlot plot, int series, int item, 
                        ItemDetails details, Shape entityArea) {
    Image image = getImage(plot, series, item, details.transX1, details.transY1);
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, details.transX1, 
                                       details.transY1, image);
        g2.drawImage(image, (int) (details.transX1 - hotspot.getX()),
                     (int) (details.transY1 - hotspot.getY()), null);
        return new Rectangle2D.Double(details.transX1 - hotspot.getX(),
                                     details.transY1 - hotspot.getY(), 
                                     image.getWidth(null), image.getHeight(null));
    }
    return entityArea;
}

private void updateCrosshairs(CrosshairState crosshairState, ItemDetails details,
                             XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, details.x1, details.y1, domainAxisIndex,
                         rangeAxisIndex, details.transX1, details.transY1, orientation);
}

private void addEntities(EntityCollection entities, Shape entityArea, XYDataset dataset,
                        int series, int item, ItemDetails details, PlotOrientation orientation,
                        Rectangle2D dataArea) {
    double xx = details.transX1;
    double yy = details.transY1;
    if (orientation == PlotOrientation.HORIZONTAL) {
        xx = details.transY1;
        yy = details.transX1;
    }

    if (entities != null && isPointInRect(dataArea, xx, yy)) {
        addEntity(entities, entityArea, dataset, series, item, xx, yy);
    }
}

// Inner class to hold item details
private static class ItemDetails {
    double x1, y1;
    double transX1, transY1;
}