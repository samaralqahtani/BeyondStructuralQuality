public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass)
{

        if (!getItemVisible(series, item)) {
            return;
        }
        XYAreaRendererState areaState = (XYAreaRendererState) state;

        // get the data points...
        DataPointPoints points = new DataPointPoints(dataset, series, item, 
                domainAxis, rangeAxis, dataArea, plot);
        
        Polygon hotspot = createHotspot(points, plot.getOrientation());

        if (item == 0) {
            initializeAreaPolygon(areaState, rangeAxis, dataArea, plot.getOrientation());
        }

        addPointToArea(areaState, points.transX1, points.transY1, plot.getOrientation());

        PlotOrientation orientation = plot.getOrientation();
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        Shape shape = null;
        if (getPlotShapes()) {
            shape = drawShape(g2, series, item, points.transX1, points.transY1, orientation);
        }

        if (getPlotLines()) {
            drawLine(g2, areaState, item, points, orientation);
        }

        // Check if the item is the last item for the series.
        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            drawArea(g2, areaState, points.transX1, points.transZero, orientation, series, dataArea);
        }

        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, points.x1, points.y1, domainAxisIndex,
                rangeAxisIndex, points.transX1, points.transY1, orientation);

        // collect entity and tool tip information...
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }

    }

    private Polygon createHotspot(DataPointPoints points, PlotOrientation orientation) {
        Polygon hotspot = new Polygon();
        if (orientation == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) points.transZero,
                    (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) ((points.transY0 + points.transY1) / 2.0),
                    (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) points.transY1, (int) points.transX1);
            hotspot.addPoint((int) ((points.transY1 + points.transY2) / 2.0),
                    (int) ((points.transX1 + points.transX2) / 2.0));
            hotspot.addPoint((int) points.transZero,
                    (int) ((points.transX1 + points.transX2) / 2.0));
        } else {
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0),
                    (int) points.transZero);
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0),
                    (int) ((points.transY0 + points.transY1) / 2.0));
            hotspot.addPoint((int) points.transX1, (int) points.transY1);
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0),
                    (int) ((points.transY1 + points.transY2) / 2.0));
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0),
                    (int) points.transZero);
        }
        return hotspot;
    }

    private void initializeAreaPolygon(XYAreaRendererState areaState, ValueAxis rangeAxis,
            Rectangle2D dataArea, PlotOrientation orientation) {
        areaState.area = new Polygon();
        double zero = rangeAxis.valueToJava2D(0.0, dataArea,
                plot.getRangeAxisEdge());
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) 0, (int) zero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) zero, (int) 0);
        }
    }

    private void addPointToArea(XYAreaRendererState areaState, double transX1, 
            double transY1, PlotOrientation orientation) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transY1, (int) transX1);
        }
    }

    private Shape drawShape(Graphics2D g2, int series, int item, 
            double transX1, double transY1, PlotOrientation orientation) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        g2.draw(shape);
        return shape;
    }

    private void drawLine(Graphics2D g2, XYAreaRendererState areaState, int item,
            DataPointPoints points, PlotOrientation orientation) {
        if (item > 0) {
            if (orientation == PlotOrientation.VERTICAL) {
                areaState.line.setLine(points.transX0, points.transY0, points.transX1, points.transY1);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                areaState.line.setLine(points.transY0, points.transX0, points.transY1, points.transX1);
            }
            g2.draw(areaState.line);
        }
    }

    private void drawArea(Graphics2D g2, XYAreaRendererState areaState, double transX1,
            double transZero, PlotOrientation orientation, int series, Rectangle2D dataArea) {
            
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) transX1);
        }

        g2.fill(areaState.area);

        if (isOutline()) {
            Shape area = areaState.area;
            Stroke outlineStroke = lookupSeriesOutlineStroke(series);
            if (outlineStroke instanceof BasicStroke) {
                BasicStroke bs = (BasicStroke) outlineStroke;
                if (bs.getDashArray() != null) {
                    Area poly = new Area(areaState.area);
                    Area clip = new Area(new Rectangle2D.Double(
                            dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                            dataArea.getWidth() + 10.0,
                            dataArea.getHeight() + 10.0));
                    poly.intersect(clip);
                    area = poly;
                }
            }
            g2.setStroke(outlineStroke);
            g2.setPaint(lookupSeriesOutlinePaint(series));
            g2.draw(area);
        }
    }

    private static class DataPointPoints {
        final double x1, y1, x0, y0, x2, y2;
        final double transX1, transY1, transX0, transY0, transX2, transY2, transZero;
        
        DataPointPoints(XYDataset dataset, int series, int item,
                ValueAxis domainAxis, ValueAxis rangeAxis, 
                Rectangle2D dataArea, XYPlot plot) {
                    
            int itemCount = dataset.getItemCount(series);
            
            // Current point
            x1 = dataset.getXValue(series, item);
            y1 = dataset.getYValue(series, item);
            if (Double.isNaN(y1)) {
                y1 = 0.0;
            }
            transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
            transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
            
            // Previous point
            x0 = dataset.getXValue(series, Math.max(item - 1, 0));
            y0 = dataset.getYValue(series, Math.max(item - 1, 0));
            if (Double.isNaN(y0)) {
                y0 = 0.0;
            }
            transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
            transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
            
            // Next point
            x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
            y2 = dataset.getYValue(series, Math.min(item + 1, itemCount - 1));
            if (Double.isNaN(y2)) {
                y2 = 0.0;
            }
            transX2 = domainAxis.valueToJava2D(x2, dataArea, plot.getDomainAxisEdge());
            transY2 = rangeAxis.valueToJava2D(y2, dataArea, plot.getRangeAxisEdge());
            
            // Zero line
            transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        }
    }