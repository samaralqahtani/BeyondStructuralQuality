public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass) {

        if (!getItemVisible(series, item)) {
            return;
        }
        XYAreaRendererState areaState = (XYAreaRendererState) state;

        double[] dataPoint = getDataPoint(dataset, series, item);
        double[] prevPoint = getPreviousPoint(dataset, series, item);
        double[] nextPoint = getNextPoint(dataset, series, item, dataset.getItemCount(series));

        double transX1 = domainAxis.valueToJava2D(dataPoint[0], dataArea, plot.getDomainAxisEdge());
        double transY1 = rangeAxis.valueToJava2D(dataPoint[1], dataArea, plot.getRangeAxisEdge());
        double transX0 = domainAxis.valueToJava2D(prevPoint[0], dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(prevPoint[1], dataArea, plot.getRangeAxisEdge());
        double transX2 = domainAxis.valueToJava2D(nextPoint[0], dataArea, plot.getDomainAxisEdge());
        double transY2 = rangeAxis.valueToJava2D(nextPoint[1], dataArea, plot.getRangeAxisEdge());

        double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        Polygon hotspot = calculateHotspot(plot, transZero, transX0, transX1, transX2, transY0, transY1, transY2);

        if (item == 0) {
            initializeArea(plot, areaState, transX1, transZero);
        }

        addPointToArea(plot, areaState, transX1, transY1);

        PlotOrientation orientation = plot.getOrientation();
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        if (getPlotShapes()) {
            drawItemShape(g2, orientation, series, item, transX1, transY1);
        }

        if (getPlotLines() && item > 0) {
            drawLine(g2, plot, areaState, transX0, transY0, transX1, transY1);
        }

        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            completeArea(g2, plot, areaState, transX1, transZero, series, dataArea);
        }

        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], domainAxisIndex,
                rangeAxisIndex, transX1, transY1, orientation);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }
    }

    private double[] getDataPoint(XYDataset dataset, int series, int item) {
        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        if (Double.isNaN(y)) {
            y = 0.0;
        }
        return new double[] {x, y};
    }

    private double[] getPreviousPoint(XYDataset dataset, int series, int item) {
        int prevItem = Math.max(item - 1, 0);
        double x = dataset.getXValue(series, prevItem);
        double y = dataset.getYValue(series, prevItem);
        if (Double.isNaN(y)) {
            y = 0.0;
        }
        return new double[] {x, y};
    }

    private double[] getNextPoint(XYDataset dataset, int series, int item, int itemCount) {
        int nextItem = Math.min(item + 1, itemCount - 1);
        double x = dataset.getXValue(series, nextItem);
        double y = dataset.getYValue(series, nextItem);
        if (Double.isNaN(y)) {
            y = 0.0;
        }
        return new double[] {x, y};
    }

    private Polygon calculateHotspot(XYPlot plot, double transZero, double transX0, double transX1, double transX2, double transY0, double transY1, double transY2) {
        Polygon hotspot = new Polygon();
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) transZero, (int) ((transX0 + transX1) / 2.0));
            hotspot.addPoint((int) ((transY0 + transY1) / 2.0), (int) ((transX0 + transX1) / 2.0));
            hotspot.addPoint((int) transY1, (int) transX1);
            hotspot.addPoint((int) ((transY1 + transY2) / 2.0), (int) ((transX1 + transX2) / 2.0));
            hotspot.addPoint((int) transZero, (int) ((transX1 + transX2) / 2.0));
        } else {
            hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) transZero);
            hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) ((transY0 + transY1) / 2.0));
            hotspot.addPoint((int) transX1, (int) transY1);
            hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) ((transY1 + transY2) / 2.0));
            hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) transZero);
        }
        return hotspot;
    }

    private void initializeArea(XYPlot plot, XYAreaRendererState areaState, double transX1, double transZero) {
        areaState.area = new Polygon();
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transZero);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) transX1);
        }
    }

    private void addPointToArea(XYPlot plot, XYAreaRendererState areaState, double transX1, double transY1) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transY1, (int) transX1);
        }
    }

    private void drawItemShape(Graphics2D g2, PlotOrientation orientation, int series, int item, double transX1, double transY1) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        g2.draw(shape);
    }

    private void drawLine(Graphics2D g2, XYPlot plot, XYAreaRendererState areaState, double transX0, double transY0, double transX1, double transY1) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.line.setLine(transX0, transY0, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(transY0, transX0, transY1, transX1);
        }
        g2.draw(areaState.line);
    }

    private void completeArea(Graphics2D g2, XYPlot plot, XYAreaRendererState areaState, double transX1, double transZero, int series, Rectangle2D dataArea) {
        PlotOrientation orientation = plot.getOrientation();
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
                    area = getClippedArea(areaState, dataArea);
                }
            }
            g2.setStroke(outlineStroke);
            g2.setPaint(lookupSeriesOutlinePaint(series));
            g2.draw(area);
        }
    }

    private Area getClippedArea(XYAreaRendererState areaState, Rectangle2D dataArea) {
        Area poly = new Area(areaState.area);
        Area clip = new Area(new Rectangle2D.Double(
                dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                dataArea.getWidth() + 10.0,
                dataArea.getHeight() + 10.0));
        poly.intersect(clip);
        return poly;
    }