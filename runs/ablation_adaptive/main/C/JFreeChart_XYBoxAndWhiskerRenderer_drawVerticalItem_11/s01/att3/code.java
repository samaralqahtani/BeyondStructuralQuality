public void drawVerticalItem(Graphics2D g2,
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

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    double xx = calculateXPosition(boxAndWhiskerData, series, item, domainAxis, dataArea, plot);
    double[] yyValues = calculateYValues(boxAndWhiskerData, series, item, rangeAxis, dataArea, plot);
    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawBoxAndWhisker(g2, xx, yyValues, width, series, item);
    drawOutliers(g2, boxAndWhiskerData, series, item, xx, width, yyValues, dataArea, rangeAxis, plot, entities);
}

private double calculateXPosition(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    Number x = boxAndWhiskerData.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double[] calculateYValues(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    Number yMax = boxAndWhiskerData.getMaxRegularValue(series, item);
    Number yMin = boxAndWhiskerData.getMinRegularValue(series, item);
    Number yMedian = boxAndWhiskerData.getMedianValue(series, item);
    Number yAverage = boxAndWhiskerData.getMeanValue(series, item);
    Number yQ1Median = boxAndWhiskerData.getQ1Value(series, item);
    Number yQ3Median = boxAndWhiskerData.getQ3Value(series, item);

    RectangleEdge location = plot.getRangeAxisEdge();
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
    double yyAverage = yAverage != null ? rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location) : 0.0;
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);

    return new double[]{yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median};
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, Rectangle2D dataArea) {
    double exactBoxWidth = getBoxWidth();
    double width = exactBoxWidth;
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    if (exactBoxWidth <= 0.0) {
        int itemCount = boxAndWhiskerData.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        if (exactBoxWidth < 3) {
            width = 3;
        }
        else if (exactBoxWidth > maxBoxWidth) {
            width = maxBoxWidth;
        }
        else {
            width = exactBoxWidth;
        }
    }
    return width;
}

private void drawBoxAndWhisker(Graphics2D g2, double xx, double[] yyValues, double width, int series, int item) {
    // draw the upper shadow
    g2.draw(new Line2D.Double(xx, yyValues[0], xx, yyValues[5]));
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[0], xx + width / 2, yyValues[0]));

    // draw the lower shadow
    g2.draw(new Line2D.Double(xx, yyValues[1], xx, yyValues[4]));
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[1], xx + width / 2, yyValues[1]));

    // draw the body
    Shape box = null;
    if (yyValues[4] > yyValues[5]) {
        box = new Rectangle2D.Double(xx - width / 2, yyValues[5], width, yyValues[4] - yyValues[5]);
    }
    else {
        box = new Rectangle2D.Double(xx - width / 2, yyValues[4], width, yyValues[5] - yyValues[4]);
    }
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);

    // draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[2], xx + width / 2, yyValues[2]));
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, double xx, double width, double[] yyValues, Rectangle2D dataArea, ValueAxis rangeAxis, XYPlot plot, EntityCollection entities) {
    // the rest of the code is the same
}