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

    double xx = calculateXValue(domainAxis, dataArea, plot, boxAndWhiskerData.getX(series, item));
    double yyMax = calculateYValue(rangeAxis, dataArea, plot, boxAndWhiskerData.getMaxRegularValue(series, item));
    double yyMin = calculateYValue(rangeAxis, dataArea, plot, boxAndWhiskerData.getMinRegularValue(series, item));
    double yyMedian = calculateYValue(rangeAxis, dataArea, plot, boxAndWhiskerData.getMedianValue(series, item));
    double yyAverage = calculateYAverage(rangeAxis, dataArea, plot, boxAndWhiskerData.getMeanValue(series, item));
    double yyQ1Median = calculateYValue(rangeAxis, dataArea, plot, boxAndWhiskerData.getQ1Value(series, item));
    double yyQ3Median = calculateYValue(rangeAxis, dataArea, plot, boxAndWhiskerData.getQ3Value(series, item));

    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series, getBoxWidth());

    drawBox(g2, series, item, xx, yyMax, yyQ3Median, yyMin, yyQ1Median, yyMedian, width);
    drawAverage(g2, xx, yyAverage, width, dataArea);
    drawOutliers(g2, plot, rangeAxis, dataArea, xx, width, boxAndWhiskerData, series, item);

    // add an entity for the item...
    if (entities != null) {
        addEntity(entities, dataset, series, item, xx, yyAverage);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double calculateXValue(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, Number x) {
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double calculateYValue(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, Number y) {
    return rangeAxis.valueToJava2D(y.doubleValue(), dataArea, plot.getRangeAxisEdge());
}

private double calculateYAverage(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, Number yAverage) {
    return yAverage != null ? calculateYValue(rangeAxis, dataArea, plot, yAverage) : 0.0;
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, double exactBoxWidth) {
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

private void drawBox(Graphics2D g2, int series, int item, double xx, double yyMax, double yyQ3Median, double yyMin, double yyQ1Median, double yyMedian, double width) {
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
    Shape box = null;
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

    // draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));
}

private void drawAverage(Graphics2D g2, double xx, double yyAverage, double width, Rectangle2D dataArea) {
    double aRadius = width / 4; // average radius
    if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private void drawOutliers(Graphics2D g2, XYPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, double xx, double width, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item) {
    double oRadius = width / 3; // outlier radius
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        if (outlier > boxAndWhiskerData.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < boxAndWhiskerData.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue()) {
            double yyOutlier = calculateYValue(rangeAxis, dataArea, plot, outlier);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        } else if (outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = calculateYValue(rangeAxis, dataArea, plot, outlier);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        }
        Collections.sort(outliers);
    }

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }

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
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, plot.getRangeAxisEdge()) + width / 4;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, plot.getRangeAxisEdge()) - width / 4;
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(width / 4, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(width / 4, g2, xx, minAxisValue);
    }
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, double xx, double yyAverage) {
    if (entities != null) {
        addEntity(entities, dataset, series, item, xx, yyAverage);
    }
}