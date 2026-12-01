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

    double xx = domainAxis.valueToJava2D(x.doubleValue(), dataArea,
            plot.getDomainAxisEdge());

    RectangleEdge location = plot.getRangeAxisEdge();
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea,
            location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea,
            location);
    double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(),
            dataArea, location);
    
    double yyAverage = calculateAverageYCoordinate(yAverage, rangeAxis, dataArea, location);
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(),
            dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(),
            dataArea, location);

    double width = calculateBoxWidth(boxAndWhiskerData, dataArea, series);

    drawItemGraphics(g2, series, item, xx, yyMax, yyMin, yyMedian, yyQ1Median, 
                     yyQ3Median, width);

    double aRadius = 0;
    double oRadius = width / 3;

    if (yAverage != null) {
        aRadius = width / 4;
        drawAverageIndicator(g2, xx, yyAverage, aRadius, dataArea);
    }

    OutlierListCollection outlierListCollection = processOutliers(
            yOutliers, boxAndWhiskerData, rangeAxis, dataArea, location, 
            xx, oRadius, series, item);

    drawOutliers(g2, outlierListCollection, aRadius, oRadius, xx, rangeAxis, 
                 dataArea, location);

    // add an entity for the item...
    Shape box = createBoxShape(xx, yyQ1Median, yyQ3Median, width);
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private double calculateAverageYCoordinate(Number yAverage, ValueAxis rangeAxis, 
                                           Rectangle2D dataArea, RectangleEdge location) {
    if (yAverage != null) {
        return rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location);
    }
    return 0.0;
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset boxAndWhiskerData, 
                                Rectangle2D dataArea, int series) {
    double exactBoxWidth = getBoxWidth();
    if (exactBoxWidth > 0.0) {
        return exactBoxWidth;
    }

    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    
    int itemCount = boxAndWhiskerData.getItemCount(series);
    exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
    
    if (exactBoxWidth < 3) {
        return 3;
    } else if (exactBoxWidth > maxBoxWidth) {
        return maxBoxWidth;
    }
    return exactBoxWidth;
}

private void drawItemGraphics(Graphics2D g2, int series, int item, 
                             double xx, double yyMax, double yyMin, double yyMedian,
                             double yyQ1Median, double yyQ3Median, double width) {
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
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);

    // draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));
}

private Shape createBoxShape(double xx, double yyQ1Median, double yyQ3Median, double width) {
    if (yyQ1Median > yyQ3Median) {
        return new Rectangle2D.Double(xx - width / 2, yyQ3Median, width,
                yyQ1Median - yyQ3Median);
    } else {
        return new Rectangle2D.Double(xx - width / 2, yyQ1Median, width,
                yyQ3Median - yyQ1Median);
    }
}

private void drawAverageIndicator(Graphics2D g2, double xx, double yyAverage, 
                                 double aRadius, Rectangle2D dataArea) {
    if ((yyAverage > (dataArea.getMinY() - aRadius))
            && (yyAverage < (dataArea.getMaxY() + aRadius))) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius,
                yyAverage - aRadius, aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private OutlierListCollection processOutliers(List yOutliers, 
                                              BoxAndWhiskerXYDataset boxAndWhiskerData,
                                              ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge location, double xx, 
                                              double oRadius, int series, int item) {
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        processSingleOutlier(outlier, outliers, outlierListCollection, 
                           boxAndWhiskerData, rangeAxis, dataArea, location, 
                           xx, oRadius, series, item);
    }
    Collections.sort(outliers);

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }

    return outlierListCollection;
}

private void processSingleOutlier(double outlier, List outliers,
                                 OutlierListCollection outlierListCollection,
                                 BoxAndWhiskerXYDataset boxAndWhiskerData,
                                 ValueAxis rangeAxis, Rectangle2D dataArea,
                                 RectangleEdge location, double xx, 
                                 double oRadius, int series, int item) {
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

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection,
                         double aRadius, double oRadius, double xx,
                         ValueAxis rangeAxis, Rectangle2D dataArea, 
                         RectangleEdge location) {
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(),
            dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(),
            dataArea, location) - aRadius;

    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, oRadius, oRadius, g2);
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