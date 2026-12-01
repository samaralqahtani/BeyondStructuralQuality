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

    double xx = domainAxis.valueToJava2D(boxAndWhiskerData.getX(series, item).doubleValue(), dataArea, plot.getDomainAxisEdge());

    RectangleEdge location = plot.getRangeAxisEdge();
    double yyMax = rangeAxis.valueToJava2D(boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(boxAndWhiskerData.getMinRegularValue(series, item).doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(boxAndWhiskerData.getMedianValue(series, item).doubleValue(), dataArea, location);
    double yyAverage = boxAndWhiskerData.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(boxAndWhiskerData.getMeanValue(series, item).doubleValue(), dataArea, location) : 0.0;
    double yyQ1Median = rangeAxis.valueToJava2D(boxAndWhiskerData.getQ1Value(series, item).doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(boxAndWhiskerData.getQ3Value(series, item).doubleValue(), dataArea, location);

    double width = calculateBoxWidth(boxAndWhiskerData, dataArea, series);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawBoxAndWhisker(g2, xx, yyMax, yyQ3Median, yyMin, yyQ1Median, width);
    drawMedian(g2, xx, yyMedian, width);
    drawAverage(g2, boxAndWhiskerData.getMeanValue(series, item), dataArea, xx, yyAverage, width);

    OutlierListCollection outlierListCollection = createOutlierListCollection(boxAndWhiskerData, series, item, dataArea, plot, rangeAxis, xx, width);
    drawOutliers(g2, outlierListCollection, width);
    drawFarOuts(g2, outlierListCollection, rangeAxis, dataArea, xx, width);

    addEntity(entities, box, dataset, series, item, xx, yyAverage, dataArea);
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset boxAndWhiskerData, Rectangle2D dataArea, int series) {
    double exactBoxWidth = getBoxWidth();
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    if (exactBoxWidth <= 0.0) {
        int itemCount = boxAndWhiskerData.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        if (exactBoxWidth < 3) {
            return 3;
        }
        else if (exactBoxWidth > maxBoxWidth) {
            return maxBoxWidth;
        }
    }
    return exactBoxWidth;
}

private void drawBoxAndWhisker(Graphics2D g2, double xx, double yyMax, double yyQ3Median, double yyMin, double yyQ1Median, double width) {
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));
    Shape box = null;
    if (yyQ1Median > yyQ3Median) {
        box = new Rectangle2D.Double(xx - width / 2, yyQ3Median, width, yyQ1Median - yyQ3Median);
    }
    else {
        box = new Rectangle2D.Double(xx - width / 2, yyQ1Median, width, yyQ3Median - yyQ1Median);
    }
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedian(Graphics2D g2, double xx, double yyMedian, double width) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));
}

private void drawAverage(Graphics2D g2, Number yAverage, Rectangle2D dataArea, double xx, double yyAverage, double width) {
    if (yAverage != null) {
        double aRadius = width / 4;
        if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private OutlierListCollection createOutlierListCollection(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea, XYPlot plot, ValueAxis rangeAxis, double xx, double width) {
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    double oRadius = width / 3;    // outlier radius

    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        if (outlier > boxAndWhiskerData.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        }
        else if (outlier < boxAndWhiskerData.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        }
        else if (outlier > boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        }
        else if (outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        }
        Collections.sort(outliers);
    }

    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }

    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, double width) {
    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, outlier.getRadius(), g2);
        }
        else {
            drawEllipse(point, outlier.getRadius(), g2);
        }
    }
}

private void drawFarOuts(Graphics2D g2, OutlierListCollection outlierListCollection, ValueAxis rangeAxis, Rectangle2D dataArea, double xx, double width) {
    double aRadius = width / 4;                 // average radius
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void addEntity(EntityCollection entities, Shape box, XYDataset dataset, int series, int item, double xx, double yyAverage, Rectangle2D dataArea) {
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}