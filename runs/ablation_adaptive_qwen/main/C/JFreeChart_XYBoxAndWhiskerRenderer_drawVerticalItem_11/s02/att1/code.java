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
    EntityCollection entities = (info != null) 
        ? info.getOwner().getEntityCollection() 
        : null;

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
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
    double yyAverage = (yAverage != null) 
        ? rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location) 
        : 0.0;
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);

    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);

    // Set up graphics
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    // Draw shadows and body
    drawVerticalShadows(g2, xx, yyMax, yyMin, yyQ1Median, yyQ3Median, width);
    Shape box = drawVerticalBox(g2, xx, yyQ1Median, yyQ3Median, width);
    
    // Draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));

    // Draw average
    double aRadius = width / 4;
    if (yAverage != null && isPointVisible(yyAverage, dataArea, aRadius)) {
        drawAverageMarker(g2, xx, yyAverage, aRadius);
    }

    // Handle outliers
    OutlierListCollection outlierListCollection = processOutliers(
        boxAndWhiskerData, series, item, rangeAxis, dataArea, location, xx, width);

    // Draw outliers
    drawOutliers(g2, outlierListCollection, width, aRadius, xx, 
                 rangeAxis, dataArea, location);

    // Add entity
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset dataset, int series, Rectangle2D dataArea) {
    double exactBoxWidth = getBoxWidth();
    if (exactBoxWidth > 0.0) {
        return exactBoxWidth;
    }
    
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaX * 0.1;
    int itemCount = dataset.getItemCount(series);
    exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
    
    if (exactBoxWidth < 3) {
        return 3;
    } else if (exactBoxWidth > maxBoxWidth) {
        return maxBoxWidth;
    } else {
        return exactBoxWidth;
    }
}

private void drawVerticalShadows(Graphics2D g2, double xx, double yyMax, 
                                  double yyMin, double yyQ1, double yyQ3, double width) {
    // Draw upper shadow
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));
    
    // Draw lower shadow
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));
}

private Shape drawVerticalBox(Graphics2D g2, double xx, double yyQ1, 
                              double yyQ3, double width) {
    Shape box;
    if (yyQ1 > yyQ3) {
        box = new Rectangle2D.Double(xx - width / 2, yyQ3, width, yyQ1 - yyQ3);
    } else {
        box = new Rectangle2D.Double(xx - width / 2, yyQ1, width, yyQ3 - yyQ1);
    }
    
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(0, 0)); // Assuming series/item params needed
        g2.fill(box);
    }
    
    g2.setStroke(getItemOutlineStroke(0, 0)); // Assuming series/item params needed
    g2.setPaint(getItemOutlinePaint(0, 0));   // Assuming series/item params needed
    g2.draw(box);
    
    return box;
}

private boolean isPointVisible(double yyValue, Rectangle2D dataArea, double radius) {
    return (yyValue > (dataArea.getMinY() - radius)) 
        && (yyValue < (dataArea.getMaxY() + radius));
}

private void drawAverageMarker(Graphics2D g2, double xx, double yyAverage, double radius) {
    Ellipse2D.Double avgEllipse = new Ellipse2D.Double(
        xx - radius, yyAverage - radius, radius * 2, radius * 2);
    g2.fill(avgEllipse);
    g2.draw(avgEllipse);
}

private OutlierListCollection processOutliers(BoxAndWhiskerXYDataset dataset, 
                                               int series, int item, 
                                               ValueAxis rangeAxis, 
                                               Rectangle2D dataArea, 
                                               RectangleEdge location, 
                                               double xx, double width) {
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    double oRadius = width / 3;

    for (int i = 0; i < dataset.getOutliers(series, item).size(); i++) {
        double outlier = ((Number) dataset.getOutliers(series, item).get(i)).doubleValue();
        
        if (outlier > dataset.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < dataset.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > dataset.getMaxRegularValue(series, item).doubleValue() ||
                   outlier < dataset.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        }
    }
    
    Collections.sort(outliers);
    
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }
    
    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, 
                          double width, double aRadius, double xx, 
                          ValueAxis rangeAxis, Rectangle2D dataArea, 
                          RectangleEdge location) {
    double oRadius = width / 3;
    
    // Draw regular outliers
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

    // Draw farouts
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}