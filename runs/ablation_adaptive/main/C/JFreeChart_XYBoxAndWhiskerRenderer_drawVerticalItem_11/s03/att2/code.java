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

    EntityCollection entities = getEntities(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    double xx = calculateXValue(domainAxis, dataArea, plot, boxAndWhiskerData, series, item);
    double[] yyValues = calculateYValues(rangeAxis, dataArea, plot, boxAndWhiskerData, series, item);
    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series);

    Shape box = drawBoxAndWhisker(g2, series, item, xx, yyValues, width);
    drawAverage(g2, xx, yyValues[3], width, dataArea);
    drawOutliers(g2, boxAndWhiskerData, series, item, xx, width, dataArea, rangeAxis, plot.getRangeAxisEdge());

    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyValues[3]);
    }
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double calculateXValue(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item) {
    Number x = boxAndWhiskerData.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double[] calculateYValues(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item) {
    double[] yyValues = new double[6];
    RectangleEdge location = plot.getRangeAxisEdge();
    yyValues[0] = rangeAxis.valueToJava2D(boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue(), dataArea, location);
    yyValues[1] = rangeAxis.valueToJava2D(boxAndWhiskerData.getMinRegularValue(series, item).doubleValue(), dataArea, location);
    yyValues[2] = rangeAxis.valueToJava2D(boxAndWhiskerData.getMedianValue(series, item).doubleValue(), dataArea, location);
    yyValues[3] = boxAndWhiskerData.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(boxAndWhiskerData.getMeanValue(series, item).doubleValue(), dataArea, location) : 0.0;
    yyValues[4] = rangeAxis.valueToJava2D(boxAndWhiskerData.getQ1Value(series, item).doubleValue(), dataArea, location);
    yyValues[5] = rangeAxis.valueToJava2D(boxAndWhiskerData.getQ3Value(series, item).doubleValue(), dataArea, location);
    return yyValues;
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset boxAndWhiskerData, int series) {
    double exactBoxWidth = getBoxWidth();
    double width = exactBoxWidth;
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    if (exactBoxWidth <= 0.0) {
        int itemCount = boxAndWhiskerData.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        width = Math.max(Math.min(exactBoxWidth, maxBoxWidth), 3);
    }
    return width;
}

private Shape drawBoxAndWhisker(Graphics2D g2, int series, int item, double xx, double[] yyValues, double width) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    // draw the upper shadow
    g2.draw(new Line2D.Double(xx, yyValues[0], xx, yyValues[5]));
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[0], xx + width / 2, yyValues[0]));

    // draw the lower shadow
    g2.draw(new Line2D.Double(xx, yyValues[1], xx, yyValues[4]));
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[1], xx + width / 2, yyValues[1]));

    // draw the body
    Shape box = yyValues[4] > yyValues[5] ? new Rectangle2D.Double(xx - width / 2, yyValues[5], width, yyValues[4] - yyValues[5]) : new Rectangle2D.Double(xx - width / 2, yyValues[4], width, yyValues[5] - yyValues[4]);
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

    return box;
}

private void drawAverage(Graphics2D g2, double xx, double yyAverage, double width, Rectangle2D dataArea) {
    double aRadius = width / 4;
    if (yyAverage > 0.0 && yyAverage > (dataArea.getMinY() - aRadius) && yyAverage < (dataArea.getMaxY() + aRadius)) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, double xx, double width, Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location) {
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    double oRadius = width / 3;
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        if (outlier > boxAndWhiskerData.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < boxAndWhiskerData.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue() || outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
            outliers.add(new Outlier(xx, rangeAxis.valueToJava2D(outlier, dataArea, location), oRadius));
        }
        Collections.sort(outliers);
    }

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }

    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + width / 4;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - width / 4;

    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, oRadius, g2);
        } else {
            drawEllipse(point, oRadius, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(width / 4, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(width / 4, g2, xx, minAxisValue);
    }
}