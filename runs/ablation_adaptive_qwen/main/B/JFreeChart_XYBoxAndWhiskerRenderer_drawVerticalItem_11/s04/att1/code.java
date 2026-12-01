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

    EntityCollection entities = getEntityCollection(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    VerticalItemData itemData = extractVerticalItemData(boxAndWhiskerData, series, item, 
                                                       domainAxis, rangeAxis, dataArea, plot);
    
    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);
    
    drawVerticalLines(g2, itemData, width);
    Shape box = drawBox(g2, itemData, width);
    drawMedian(g2, itemData, width);
    
    double aRadius = width / 4;
    double oRadius = width / 3;
    
    if (itemData.yAverage != null) {
        drawAverage(g2, itemData, aRadius, dataArea);
    }

    OutlierProcessingResult result = processOutliers(boxAndWhiskerData, series, item, 
                                                     rangeAxis, dataArea, oRadius, itemData.xx);
    
    drawOutliers(g2, result.outlierListCollection, width, oRadius, aRadius, 
                 rangeAxis, dataArea, itemData.xx);
    
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, itemData.xx, 
                  itemData.yyAverage);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class VerticalItemData {
    final double xx;
    final double yyMax;
    final double yyMin;
    final double yyMedian;
    final double yyAverage;
    final double yyQ1Median;
    final double yyQ3Median;
    final Number yAverage;
}

private VerticalItemData extractVerticalItemData(BoxAndWhiskerXYDataset boxAndWhiskerData,
                                                 int series, int item,
                                                 ValueAxis domainAxis, ValueAxis rangeAxis,
                                                 Rectangle2D dataArea, XYPlot plot) {
    Number x = boxAndWhiskerData.getX(series, item);
    Number yMax = boxAndWhiskerData.getMaxRegularValue(series, item);
    Number yMin = boxAndWhiskerData.getMinRegularValue(series, item);
    Number yMedian = boxAndWhiskerData.getMedianValue(series, item);
    Number yAverage = boxAndWhiskerData.getMeanValue(series, item);
    Number yQ1Median = boxAndWhiskerData.getQ1Value(series, item);
    Number yQ3Median = boxAndWhiskerData.getQ3Value(series, item);

    double xx = domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
    RectangleEdge location = plot.getRangeAxisEdge();
    
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
    double yyAverage = (yAverage != null) ? 
                      rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location) : 0.0;
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);

    return new VerticalItemData(xx, yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median, yAverage);
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, 
                                Rectangle2D dataArea) {
    double exactBoxWidth = getBoxWidth();
    if (exactBoxWidth > 0.0) {
        return exactBoxWidth;
    }
    
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaX * 0.1;
    int itemCount = boxAndWhiskerData.getItemCount(series);
    exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
    
    if (exactBoxWidth < 3) {
        return 3;
    } else if (exactBoxWidth > maxBoxWidth) {
        return maxBoxWidth;
    } else {
        return exactBoxWidth;
    }
}

private void drawVerticalLines(Graphics2D g2, VerticalItemData itemData, double width) {
    g2.setPaint(getItemPaint(series, item));
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    // Draw upper shadow
    g2.draw(new Line2D.Double(itemData.xx, itemData.yyMax, itemData.xx, itemData.yyQ3Median));
    g2.draw(new Line2D.Double(itemData.xx - width / 2, itemData.yyMax, 
                              itemData.xx + width / 2, itemData.yyMax));

    // Draw lower shadow
    g2.draw(new Line2D.Double(itemData.xx, itemData.yyMin, itemData.xx, itemData.yyQ1Median));
    g2.draw(new Line2D.Double(itemData.xx - width / 2, itemData.yyMin, 
                              itemData.xx + width / 2, itemData.yyMin));
}

private Shape drawBox(Graphics2D g2, VerticalItemData itemData, double width) {
    Shape box;
    if (itemData.yyQ1Median > itemData.yyQ3Median) {
        box = new Rectangle2D.Double(itemData.xx - width / 2, itemData.yyQ3Median, width,
                                     itemData.yyQ1Median - itemData.yyQ3Median);
    } else {
        box = new Rectangle2D.Double(itemData.xx - width / 2, itemData.yyQ1Median, width,
                                     itemData.yyQ3Median - itemData.yyQ1Median);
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

private void drawMedian(Graphics2D g2, VerticalItemData itemData, double width) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(itemData.xx - width / 2, itemData.yyMedian, 
                              itemData.xx + width / 2, itemData.yyMedian));
}

private void drawAverage(Graphics2D g2, VerticalItemData itemData, double aRadius, 
                        Rectangle2D dataArea) {
    if ((itemData.yyAverage > (dataArea.getMinY() - aRadius)) &&
        (itemData.yyAverage < (dataArea.getMaxY() + aRadius))) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(itemData.xx - aRadius,
                                                          itemData.yyAverage - aRadius, 
                                                          aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private static class OutlierProcessingResult {
    final OutlierListCollection outlierListCollection;
    
    OutlierProcessingResult(OutlierListCollection outlierListCollection) {
        this.outlierListCollection = outlierListCollection;
    }
}

private OutlierProcessingResult processOutliers(BoxAndWhiskerXYDataset boxAndWhiskerData,
                                               int series, int item,
                                               ValueAxis rangeAxis, Rectangle2D dataArea,
                                               double oRadius, double xx) {
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    RectangleEdge location = rangeAxis.getRangeAxisEdge();
    
    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        
        if (outlier > boxAndWhiskerData.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < boxAndWhiskerData.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue() ||
                   outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outlierListCollection.add(new Outlier(xx, yyOutlier, oRadius));
        }
    }
    
    return new OutlierProcessingResult(outlierListCollection);
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection,
                         double width, double oRadius, double aRadius,
                         ValueAxis rangeAxis, Rectangle2D dataArea, double xx) {
    RectangleEdge location = rangeAxis.getRangeAxisEdge();
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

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