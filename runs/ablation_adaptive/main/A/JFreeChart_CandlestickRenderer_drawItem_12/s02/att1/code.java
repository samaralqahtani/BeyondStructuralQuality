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

    if (!isOrientationValid(plot)) {
        return;
    }

    EntityCollection entities = getEntities(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    double[] values = getValues(highLowData, series, item);
    double[] transformedValues = transformValues(plot, domainAxis, rangeAxis, dataArea, values);

    double volumeWidth;
    double stickWidth;
    if (this.candleWidth > 0) {
        volumeWidth = this.candleWidth;
        stickWidth = this.candleWidth;
    } else {
        double xxWidth = calculateWidth(highLowData, series, dataArea, domainAxis, plot.getDomainAxisEdge());
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, dataArea, volumeWidth);
    }

    setPaint(g2, outlinePaint, p);

    double[] openCloseValues = getOpenCloseValues(transformedValues);
    double[] highLowValues = getHighLowValues(values);

    drawUpperShadow(g2, highLowValues, openCloseValues);
    drawLowerShadow(g2, highLowValues, openCloseValues);

    Rectangle2D body = drawBody(g2, transformedValues, openCloseValues, stickWidth, p);
    drawOutline(g2, body, outlinePaint, p);

    if (entities != null) {
        addEntity(entities, body, dataset, series, item, 0.0, 0.0);
    }
}