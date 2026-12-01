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

    // setup for collecting optional entity info...
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    Number x = boxAndWhiskerData.getX(series, item);
    Number yMax = boxAndWhiskerData.getMaxRegularValue(series, item);
    Number yMin = boxAndWhiskerData.getMinRegularValue(series, item);
    Number yMedian = boxAndWhiskerData.getMedianValue(series, item);
    Number yAverage = boxAndWhiskerData.getMeanValue(series, item);
    Number yQ1Median = boxAndWhiskerData.getQ1Value(series, item);
    Number yQ3Median = boxAndWhiskerData.getQ3Value(series, item);
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);

    double xx = domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());

    RectangleEdge location = plot.getRangeAxisEdge();
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
    double yyAverage = getYAverageCoordinate(yAverage, rangeAxis, dataArea, location);
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);

    double width = calculateBoxWidth(getBoxWidth(), dataArea, boxAndWhiskerData.getItemCount(series));

    g2.setPaint(getItemPaint(series, item));
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    // draw the upper shadow
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));

    // draw the lower shadow
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));

    // draw the body
    Shape box = createBoxShape(xx, yyQ1Median, yyQ3Median, width);
    drawBox(g2, box, series, item);

    // draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));

    double aRadius = 0;                 // average radius
    double oRadius = width / 3;    // outlier radius

    // draw average - SPECIAL AIMS REQUIREMENT
    if (yAverage != null) {
        aRadius = width / 4;
        drawAverageMarker(g2, xx, yyAverage, aRadius, dataArea);
    }

    OutlierListCollection outlierListCollection = processOutliers(yOutliers, boxAndWhiskerData, 
                                                                  rangeAxis, dataArea, location, 
                                                                  series, item, xx, oRadius);

    // draw outliers
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    drawOutliers(g2, outlierListCollection, width, oRadius, xx, maxAxisValue, minAxisValue, aRadius);

    // add an entity for the item...
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private double getYAverageCoordinate(Number yAverage, ValueAxis rangeAxis, 
                                   Rectangle2D dataArea, RectangleEdge location) {
    if (yAverage != null) {
        return rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location);
    }
    return 0.0;
}

private double calculateBoxWidth(double exactBoxWidth, Rectangle2D dataArea, int itemCount) {
    double width = exactBoxWidth;
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    
    if (exactBoxWidth <= 0.0) {
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        if (exactBoxWidth < 3) {
            width = 3;
        } else if (exactBoxWidth > maxBoxWidth) {
            width = maxBoxWidth;
        } else {
            width = exactBoxWidth;
        }
    }
    return width;
}

private Shape createBoxShape(double xx, double yyQ1Median, double yyQ3Median, double width) {
    if (yyQ1Median > yyQ3Median) {
        return new Rectangle2D.Double(xx - width / 2, yyQ3Median, width, yyQ1Median - yyQ3Median);
    } else {
        return new Rectangle2D.Double(xx - width / 2, yyQ1Median, width, yyQ3Median - yyQ1Median);
    }
}

private void drawBox(Graphics2D g2, Shape box, int series, int item) {
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawAverageMarker(Graphics2D g2, double xx, double yyAverage, 
                              double aRadius, Rectangle2D dataArea) {
    if ((yyAverage > (dataArea.getMinY() - aRadius)) && 
        (yyAverage < (dataArea.getMaxY() + aRadius))) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius,
                yyAverage - aRadius, aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private OutlierListCollection processOutliers(List yOutliers, 
                                              BoxAndWhiskerXYDataset boxAndWhiskerData,
                                              ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge location, int series, int item,
                                              double xx, double oRadius) {
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        processOutlier(outlier, boxAndWhiskerData, rangeAxis, dataArea, location,
                      series, item, xx, oRadius, outlierListCollection, outliers);
    }
    Collections.sort(outliers);

    // Process outliers. Each outlier is either added to the appropriate
    // outlier list or a new outlier list is made
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }
    
    return outlierListCollection;
}

private void processOutlier(double outlier, BoxAndWhiskerXYDataset boxAndWhiskerData,
                           ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location,
                           int series, int item, double xx, double oRadius,
                           OutlierListCollection outlierListCollection, List outliers) {
    double maxValue = boxAndWhiskerData.getMaxOutlier(series, item).doubleValue();
    double minValue = boxAndWhiskerData.getMinOutlier(series, item).doubleValue();
    double maxRegularValue = boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue();
    double minRegularValue = boxAndWhiskerData.getMinRegularValue(series, item).doubleValue();
    double yyOutlier;

    if (outlier > maxValue) {
        outlierListCollection.setHighFarOut(true);
    } else if (outlier < minValue) {
        outlierListCollection.setLowFarOut(true);
    } else if (outlier > maxRegularValue) {
        yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx, yyOutlier, oRadius));
    } else if (outlier < minRegularValue) {
        yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx, yyOutlier, oRadius));
    }
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection,
                         double width, double oRadius, double xx, 
                         double maxAxisValue, double minAxisValue, double aRadius) {
    // draw outliers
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

    // draw farout
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}