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

    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;
    
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    // Get all data values
    Number[] values = getDataValues(boxAndWhiskerData, series, item);
    Number x = values[0];
    Number yMax = values[1];
    Number yMin = values[2];
    Number yMedian = values[3];
    Number yAverage = values[4];
    Number yQ1Median = values[5];
    Number yQ3Median = values[6];
    
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);

    // Convert to Java2D coordinates
    double xx = domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
    RectangleEdge location = plot.getRangeAxisEdge();
    
    double[] yCoords = convertValuesToCoordinates(rangeAxis, dataArea, location, 
                                                  yMax, yMin, yMedian, yAverage, yQ1Median, yQ3Median);

    double yyMax = yCoords[0];
    double yyMin = yCoords[1];
    double yyMedian = yCoords[2];
    double yyAverage = yCoords[3];
    double yyQ1Median = yCoords[4];
    double yyQ3Median = yCoords[5];

    // Calculate box width
    double width = calculateBoxWidth(getBoxWidth(), dataArea, boxAndWhiskerData, series);

    // Set up graphics
    g2.setPaint(getItemPaint(series, item));
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    // Draw shadows and body
    drawBoxAndWhiskerElements(g2, xx, width, yyMax, yyQ3Median, yyMin, yyQ1Median, 
                              yyMedian, fillBox, lookupBoxPaint(series, item), 
                              getItemOutlineStroke(series, item), getItemOutlinePaint(series, item));

    // Draw average
    double aRadius = 0;
    if (yAverage != null) {
        aRadius = width / 4;
        if ((yyAverage > (dataArea.getMinY() - aRadius)) && 
            (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius,
                    yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }

    double oRadius = width / 3;

    // Process outliers
    OutlierListCollection outlierListCollection = processOutliers(yOutliers, 
                                                                  boxAndWhiskerData, 
                                                                  series, item, 
                                                                  rangeAxis, dataArea, 
                                                                  location, xx, oRadius);

    // Draw outliers
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    drawOutliers(g2, outlierListCollection, oRadius, width, aRadius, xx, maxAxisValue, minAxisValue);

    // Add entity
    Rectangle2D box = createBoxRectangle(xx, width, yyQ1Median, yyQ3Median);
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private Number[] getDataValues(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item) {
    Number[] values = new Number[7];
    values[0] = boxAndWhiskerData.getX(series, item);
    values[1] = boxAndWhiskerData.getMaxRegularValue(series, item);
    values[2] = boxAndWhiskerData.getMinRegularValue(series, item);
    values[3] = boxAndWhiskerData.getMedianValue(series, item);
    values[4] = boxAndWhiskerData.getMeanValue(series, item);
    values[5] = boxAndWhiskerData.getQ1Value(series, item);
    values[6] = boxAndWhiskerData.getQ3Value(series, item);
    return values;
}

private double[] convertValuesToCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                          RectangleEdge location, Number yMax, 
                                          Number yMin, Number yMedian, Number yAverage, 
                                          Number yQ1Median, Number yQ3Median) {
    double[] coords = new double[6];
    coords[0] = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    coords[1] = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    coords[2] = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
    
    if (yAverage != null) {
        coords[3] = rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location);
    } else {
        coords[3] = 0.0;
    }
    
    coords[4] = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    coords[5] = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);
    
    return coords;
}

private double calculateBoxWidth(double exactBoxWidth, Rectangle2D dataArea, 
                                BoxAndWhiskerXYDataset boxAndWhiskerData, int series) {
    double width = exactBoxWidth;
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    
    if (exactBoxWidth <= 0.0) {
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

private void drawBoxAndWhiskerElements(Graphics2D g2, double xx, double width,
                                      double yyMax, double yyQ3Median,
                                      double yyMin, double yyQ1Median,
                                      double yyMedian, boolean fillBox,
                                      Paint boxPaint, Stroke outlineStroke, Paint outlinePaint) {
    // Draw upper shadow
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));

    // Draw lower shadow
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));

    // Draw body
    Rectangle2D box = createBoxRectangle(xx, width, yyQ1Median, yyQ3Median);
    
    if (fillBox) {
        g2.setPaint(boxPaint);
        g2.fill(box);
    }
    
    g2.setStroke(outlineStroke);
    g2.setPaint(outlinePaint);
    g2.draw(box);

    // Draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));
}

private Rectangle2D createBoxRectangle(double xx, double width, double yyQ1Median, double yyQ3Median) {
    if (yyQ1Median > yyQ3Median) {
        return new Rectangle2D.Double(xx - width / 2, yyQ3Median, width, yyQ1Median - yyQ3Median);
    } else {
        return new Rectangle2D.Double(xx - width / 2, yyQ1Median, width, yyQ3Median - yyQ1Median);
    }
}

private OutlierListCollection processOutliers(List yOutliers, 
                                             BoxAndWhiskerXYDataset boxAndWhiskerData,
                                             int series, int item, 
                                             ValueAxis rangeAxis, Rectangle2D dataArea, 
                                             RectangleEdge location, double xx, double oRadius) {
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    List outliers = new ArrayList();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        double maxOutlier = boxAndWhiskerData.getMaxOutlier(series, item).doubleValue();
        double minOutlier = boxAndWhiskerData.getMinOutlier(series, item).doubleValue();
        double maxRegularValue = boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue();
        double minRegularValue = boxAndWhiskerData.getMinRegularValue(series, item).doubleValue();

        if (outlier > maxOutlier) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < minOutlier) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > maxRegularValue || outlier < minRegularValue) {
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
                         double oRadius, double width, double aRadius, 
                         double xx, double maxAxisValue, double minAxisValue) {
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