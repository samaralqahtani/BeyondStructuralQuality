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

        if (pass == 0) {
            drawShading(state, dataArea, plot, domainAxis, rangeAxis, dataset, series, item, g2);
        }
        if (isLinePass(pass)) {
            drawLine(state, g2, plot, dataset, pass, series, item, domainAxis, rangeAxis, dataArea);
        }
        if (isItemPass(pass)) {
            drawSecondaryPass(g2, plot, dataset, pass, series, item, domainAxis, dataArea, rangeAxis, crosshairState, getEntities(info));
        }
    }

    private void drawShading(XYItemRendererState state, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, Graphics2D g2) {
        IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
        State drState = (State) state;

        double x = intervalDataset.getXValue(series, item);
        double yLow = intervalDataset.getStartYValue(series, item);
        double yHigh  = intervalDataset.getEndYValue(series, item);

        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();

        double xx = domainAxis.valueToJava2D(x, dataArea, xAxisLocation);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, yAxisLocation);
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, yAxisLocation);

        addCoordinatesToState(plot.getOrientation(), drState, xx, yyLow, yyHigh);

        if (item == (dataset.getItemCount(series) - 1)) {
            drawArea(g2, series, item, drState);
        }
    }

    private void addCoordinatesToState(PlotOrientation orientation, State drState, double xx, double yyLow, double yyHigh) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            drState.lowerCoordinates.add(new double[] {yyLow, xx});
            drState.upperCoordinates.add(new double[] {yyHigh, xx});
        } else if (orientation == PlotOrientation.VERTICAL) {
            drState.lowerCoordinates.add(new double[] {xx, yyLow});
            drState.upperCoordinates.add(new double[] {xx, yyHigh});
        }
    }

    private void drawArea(Graphics2D g2, int series, int item, State drState) {
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, this.alpha));
        g2.setPaint(getItemFillPaint(series, item));
        GeneralPath area = createAreaPath(drState);
        g2.fill(area);
        g2.setComposite(originalComposite);

        drState.lowerCoordinates.clear();
        drState.upperCoordinates.clear();
    }

    private GeneralPath createAreaPath(State drState) {
        GeneralPath area = new GeneralPath();
        double[] coords = (double[]) drState.lowerCoordinates.get(0);
        area.moveTo((float) coords[0], (float) coords[1]);
        for (int i = 1; i < drState.lowerCoordinates.size(); i++) {
            coords = (double[]) drState.lowerCoordinates.get(i);
            area.lineTo((float) coords[0], (float) coords[1]);
        }
        int count = drState.upperCoordinates.size();
        coords = (double[]) drState.upperCoordinates.get(count - 1);
        area.lineTo((float) coords[0], (float) coords[1]);
        for (int i = count - 2; i >= 0; i--) {
            coords = (double[]) drState.upperCoordinates.get(i);
            area.lineTo((float) coords[0], (float) coords[1]);
        }
        area.closePath();
        return area;
    }

    private void drawLine(XYItemRendererState state, Graphics2D g2, XYPlot plot, XYDataset dataset, int pass, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea) {
        if (item == 0) {
            State s = (State) state;
            s.seriesPath.reset();
            s.setLastPointGood(false);
        }

        if (getItemLineVisible(series, item)) {
            drawPrimaryLineAsPath(state, g2, plot, dataset, pass, series, item, domainAxis, rangeAxis, dataArea);
        }
    }

    private EntityCollection getEntities(PlotRenderingInfo info) {
        if (info != null) {
            return info.getOwner().getEntityCollection();
        }
        return null;
    }