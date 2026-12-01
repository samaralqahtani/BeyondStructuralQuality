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

    boolean horiz = getOrientation(plot);
    if (horiz == null) return;

    EntityCollection entities = getEntities(info);

    OHLCDataset highLowData = (OHLCDataset) dataset;

    double[] values = getValues(highLowData, series, item);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(values[0], dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double[] yyValues = getRangeValues(rangeAxis, values, dataArea, edge);

    double[] widths = getWidths(horiz, highLowData, series, dataArea, domainEdge, dataset, xx);

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    drawVolume(g2, horiz, dataArea, xx, widths[0], highLowData, series, item);

    setPaint(g2, outlinePaint, p);

    double[] openCloseValues = getOpenCloseValues(yyValues[2], yyValues[3], values[2], values[3]);

    drawShadows(g2, horiz, xx, yyValues[0], yyValues[1], openCloseValues, values);

    drawBody(g2, horiz, xx, widths[1], openCloseValues, values, p);

    if (entities != null) {
        addEntity(entities, getHotspot(horiz, xx, widths[1], yyValues, values), dataset, series, item, 0.0, 0.0);
    }
}