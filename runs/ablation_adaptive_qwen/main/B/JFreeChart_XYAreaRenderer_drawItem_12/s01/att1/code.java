public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass)
{

        if (!getItemVisible(series, item)) {
            return;
        }
        XYAreaRendererState areaState = (XYAreaRendererState) state;

        // get the data point...
        double x1 = dataset.getXValue(series, item);
        double y1 = dataset.getYValue(series, item);
        if (Double.isNaN(y1)) {
            y1 = 0.0;
        }
        double transX1 = domainAxis.valueToJava2D(x1, dataArea,
                plot.getDomainAxisEdge());
        double transY1 = rangeAxis.valueToJava2D(y1, dataArea,
                plot.getRangeAxisEdge());

        // get the previous point and the next point so we can calculate a
        // "hot spot" for the area (used by the chart entity)...
        int itemCount = dataset.getItemCount(series);
        double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
        double y0 = dataset.getYValue(series, Math.max(item - 1, 0));
        if (Double.isNaN(y0)) {
            y0 = 0.0;
        }
        double transX0 = domainAxis.valueToJava2D(x0, dataArea,
                plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea,
                plot.getRangeAxisEdge());

        double x2 = dataset.getXValue(series, Math.min(item + 1,
                itemCount - 1));
        double y2 = dataset.getYValue(series, Math.min(item + 1,
                itemCount - 1));
        if (Double.isNaN(y2)) {
            y2 = 0.0;
        }
        double transX2 = domainAxis.valueToJava2D(x2, dataArea,
                plot.getDomainAxisEdge());
        double transY2 = rangeAxis.valueToJava2D(y2, dataArea,
                plot.getRangeAxisEdge());

        double transZero = rangeAxis.valueToJava2D(0.0, dataArea,
                plot.getRangeAxisEdge());
        
        Polygon hotspot = createHotspot(plot, transX0, transX1, transX2, 
                transY0, transY1, transY2, transZero);
                
        processAreaPolygon(areaState, plot, dataArea, transX1, transY1, transZero);
        
        PlotOrientation orientation = plot.getOrientation();
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        Shape shape = null;
        if (getPlotShapes()) {
            shape = getItemShape(series, item);
            shape = createTranslatedShape(orientation, shape, transX1, transY1);
            g2.draw(shape);
        }

        if (getPlotLines()) {
            drawLineSegment(g2, areaState, orientation, transX0, transY0, transX1, transY1, item);
        }

        // Check if the item is the last item for the series.
        // and number of items > 0.  We can't draw an area for a single point.
        if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
            closeAndDrawArea(g2, areaState, orientation, transX1, transZero);
            
            // draw an outline around the Area.
            if (isOutline()) {
                drawAreaOutline(g2, areaState, dataArea, series);
            }
        }

        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
                rangeAxisIndex, transX1, transY1, orientation);

        // collect entity and tool tip information...
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }

    }

    private Polygon createHotspot(XYPlot plot, double transX0, double transX1, 
            double transX2, double transY0, double transY1, double transY2, double transZero) {
        Polygon hotspot = new Polygon();
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) transZero, (int) ((transX0 + transX1) / 2.0));
            hotspot.addPoint((int) ((transY0 + transY1) / 2.0), (int) ((transX0 + transX1) / 2.0));
            hotspot.addPoint((int) transY1, (int) transX1);
            hotspot.addPoint((int) ((transY1 + transY2) / 2.0), (int) ((transX1 + transX2) / 2.0));
            hotspot.addPoint((int) transZero, (int) ((transX1 + transX2) / 2.0));
        } else {  // vertical orientation
            hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) transZero);
            hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) ((transY0 + transY1) / 2.0));
            hotspot.addPoint((int) transX1, (int) transY1);
            hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) ((transY1 + transY2) / 2.0));
            hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) transZero);
        }
        return hotspot;
    }

    private void processAreaPolygon(XYAreaRendererState areaState, XYPlot plot, 
            Rectangle2D dataArea, double transX1, double transY1, double transZero) {
        if (areaState.area == null) {  // create a new area polygon for the series
            areaState.area = new Polygon();
            // the first point is (x, 0)
            double zero = transZero;
            if (plot.getOrientation() == PlotOrientation.VERTICAL) {
                areaState.area.addPoint((int) transX1, (int) zero);
            } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
                areaState.area.addPoint((int) zero, (int) transX1);
            }
        }

        // Add each point to Area (x, y)
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transY1, (int) transX1);
        }
    }

    private Shape createTranslatedShape(PlotOrientation orientation, Shape shape, 
            double transX1, double transY1) {
        if (orientation == PlotOrientation.VERTICAL) {
            return ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            return ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        return shape;
    }

    private void drawLineSegment(Graphics2D g2, XYAreaRendererState areaState, 
            PlotOrientation orientation, double transX0, double transY0, 
            double transX1, double transY1, int item) {
        if (item > 0) {
            if (orientation == PlotOrientation.VERTICAL) {
                areaState.line.setLine(transX0, transY0, transX1, transY1);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                areaState.line.setLine(transY0, transX0, transY1, transX1);
            }
            g2.draw(areaState.line);
        }
    }

    private void closeAndDrawArea(Graphics2D g2, XYAreaRendererState areaState, 
            PlotOrientation orientation, double transX1, double transZero) {
        if (orientation == PlotOrientation.VERTICAL) {
            // Add the last point (x,0)
            areaState.area.addPoint((int) transX1, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            // Add the last point (x,0)
            areaState.area.addPoint((int) transZero, (int) transX1);
        }
        g2.fill(areaState.area);
    }

    private void drawAreaOutline(Graphics2D g2, XYAreaRendererState areaState, 
            Rectangle2D dataArea, int series) {
        Shape area = areaState.area;

        // Java2D has some issues drawing dashed lines around "large"
        // geometrical shapes - for example, see bug 6620013 in the
        // Java bug database.  So, we'll check if the outline is
        // dashed and, if it is, do our own clipping before drawing
        // the outline...
        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                Area poly = new Area(areaState.area);
                // we make the clip region slightly larger than the
                // dataArea so that the clipped edges don't show lines
                // on the chart
                Area clip = new Area(new Rectangle2D.Double(
                        dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                        dataArea.getWidth() + 10.0,
                        dataArea.getHeight() + 10.0));
                poly.intersect(clip);
                area = poly;
            }
        } // end of workaround

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(area);
    }