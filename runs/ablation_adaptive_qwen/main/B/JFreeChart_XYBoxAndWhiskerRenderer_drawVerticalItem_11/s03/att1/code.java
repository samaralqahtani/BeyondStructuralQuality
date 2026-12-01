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
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);

    double yyAverage = calculateAverageCoordinate(yAverage, rangeAxis, dataArea, location);

    double width = calculateBoxWidth(getBoxWidth(), dataArea, boxAndWhiskerData, series);

    g2.setPaint(getItemPaint(series, item));
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    drawVerticalLines(g2, xx, yyMax, yyMin, yyQ1Median, yyQ3Median, width);

    Shape box = drawBox(g2, xx, yyQ1Median, yyQ3Median, width);

    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));

    double aRadius = width / 4;
    double oRadius = width / 3;

    if (yAverage != null) {
        drawAverageMarker(g2, xx, yyAverage, aRadius, dataArea);
    }

    OutlierListCollection outlierListCollection = processOutliers(yOutliers, boxAndWhiskerData, series, item, rangeAxis, dataArea, location, xx, oRadius);

    drawOutliers(g2, outlierListCollection, width, oRadius, aRadius, rangeAxis, dataArea, xx);

    // add an entity for the item...
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private double calculateAverageCoordinate(Number yAverage, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location) {
    if (yAverage != null) {
        return rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location);
    }
    return 0.0;
}

private double calculateBoxWidth(double exactBoxWidth, Rectangle2D dataArea, BoxAndWhiskerXYDataset boxAndWhiskerData, int series) {
    double width = exactBoxWidth;
    if (exactBoxWidth <= 0.0) {
        double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
        double maxBoxWidth = dataAreaX * 0.1;
        int itemCount = boxAndWhiskerData.getItemCount(series);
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

private void drawVerticalLines(Graphics2D g2, double xx, double yyMax, double yyMin, double yyQ1Median, double yyQ3Median, double width) {
    // draw the upper shadow
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));

    // draw the lower shadow
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));
}

private Shape drawBox(Graphics2D g2, double xx, double yyQ1Median, double yyQ3Median, double width) {
    Shape box;
    if (yyQ1Median > yyQ3Median) {
        box = new Rectangle2D.Double(xx - width / 2, yyQ3Median, width, yyQ1Median - yyQ3Median);
    } else {
        box = new Rectangle2D.Double(xx - width / 2, yyQ1Median, width, yyQ3Median - yyQ1Median);
    }
    
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
    
    return box;
}

private void drawAverageMarker(Graphics2D g2, double xx, double yyAverage, double aRadius, Rectangle2D dataArea) {
    if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private OutlierListCollection processOutliers(List yOutliers, 
                                             BoxAndWhiskerXYDataset boxAndWhiskerData, 
                                             int series, 
                                             int item, 
                                             ValueAxis rangeAxis, 
                                             Rectangle2D dataArea, 
                                             RectangleEdge location, 
                                             double xx, 
                                             double oRadius) {
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        processSingleOutlier(outlier, boxAndWhiskerData, series, item, rangeAxis, dataArea, location, xx, oRadius, outliers, outlierListCollection);
    }
    Collections.sort(outliers);

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }

    return outlierListCollection;
}

private void processSingleOutlier(double outlier,
                                BoxAndWhiskerXYDataset boxAndWhiskerData,
                                int series,
                                int item,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                RectangleEdge location,
                                double xx,
                                double oRadius,
                                List outliers,
                                OutlierListCollection outlierListCollection) {
    if (outlier > boxAndWhiskerData.getMaxOutlier(series, item).doubleValue()) {
        outlierListCollection.setHighFarOut(true);
    } else if (outlier < boxAndWhiskerData.getMinOutlier(series, item).doubleValue()) {
        outlierListCollection.setLowFarOut(true);
    } else if (outlier > boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue()) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx, yyOutlier, oRadius));
    } else if (outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx, yyOutlier, oRadius));
    }
}

private void drawOutliers(Graphics2D g2, 
                         OutlierListCollection outlierListCollection, 
                         double width, 
                         double oRadius, 
                         double aRadius, 
                         ValueAxis rangeAxis, 
                         Rectangle2D dataArea, 
                         double xx) {
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, plot.getRangeAxisEdge()) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, plot.getRangeAxisEdge()) - aRadius;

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
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}