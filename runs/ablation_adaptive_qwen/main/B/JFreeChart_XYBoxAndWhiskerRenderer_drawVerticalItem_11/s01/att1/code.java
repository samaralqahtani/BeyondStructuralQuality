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
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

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

    double yyAverage = (yAverage != null) ? 
        rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location) : 0.0;

    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);

    // Set up graphics
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    // Draw shadows and body
    drawVerticalShadows(g2, xx, yyMax, yyMin, yyQ1Median, yyQ3Median, width);
    Shape box = drawVerticalBox(g2, xx, yyQ1Median, yyQ3Median, width, series, item);

    // Draw median line
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));

    // Handle average and outliers
    double aRadius = width / 4;
    double oRadius = width / 3;

    drawAverageIfNeeded(g2, xx, yyAverage, aRadius, dataArea);
    drawOutliers(g2, boxAndWhiskerData, series, item, xx, rangeAxis, dataArea, 
                 location, oRadius, aRadius, width);

    // Add entity for the item
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset boxAndWhiskerData, 
                                int series, Rectangle2D dataArea) {
    double exactBoxWidth = getBoxWidth();
    
    if (exactBoxWidth <= 0.0) {
        double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
        double maxBoxWidth = dataAreaX * 0.1;
        int itemCount = boxAndWhiskerData.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        
        if (exactBoxWidth < 3) {
            return 3;
        } else if (exactBoxWidth > maxBoxWidth) {
            return maxBoxWidth;
        }
    }
    
    return exactBoxWidth;
}

private void drawVerticalShadows(Graphics2D g2, double xx, double yyMax, 
                                 double yyMin, double yyQ1Median, double yyQ3Median, 
                                 double width) {
    // Draw upper shadow
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));

    // Draw lower shadow
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));
}

private Shape drawVerticalBox(Graphics2D g2, double xx, double yyQ1Median, 
                              double yyQ3Median, double width, int series, int item) {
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

private void drawAverageIfNeeded(Graphics2D g2, double xx, double yyAverage, 
                                double aRadius, Rectangle2D dataArea) {
    if (!((Double) yyAverage).isNaN()) {
        if ((yyAverage > (dataArea.getMinY() - aRadius)) 
                && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(
                xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerXYDataset boxAndWhiskerData,
                         int series, int item, double xx, ValueAxis rangeAxis,
                         Rectangle2D dataArea, RectangleEdge location,
                         double oRadius, double aRadius, double width) {
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    // Process outliers from the dataset
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        processOutlier(outlier, boxAndWhiskerData, series, item, xx, rangeAxis, 
                      dataArea, location, oRadius, outlierListCollection, outliers);
    }
    Collections.sort(outliers);

    // Add outliers to collection
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }

    // Draw outliers
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), 
                                                 dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), 
                                                  dataArea, location) - aRadius;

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

    // Draw farout indicators
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void processOutlier(double outlier, BoxAndWhiskerXYDataset boxAndWhiskerData,
                           int series, int item, double xx, ValueAxis rangeAxis,
                           Rectangle2D dataArea, RectangleEdge location, double oRadius,
                           OutlierListCollection outlierListCollection, List outliers) {
    double maxValue = boxAndWhiskerData.getMaxOutlier(series, item).doubleValue();
    double minValue = boxAndWhiskerData.getMinOutlier(series, item).doubleValue();
    double maxRegularValue = boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue();
    double minRegularValue = boxAndWhiskerData.getMinRegularValue(series, item).doubleValue();

    if (outlier > maxValue) {
        outlierListCollection.setHighFarOut(true);
    } else if (outlier < minValue) {
        outlierListCollection.setLowFarOut(true);
    } else if (outlier > maxRegularValue || outlier < minRegularValue) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx, yyOutlier, oRadius));
    }
}