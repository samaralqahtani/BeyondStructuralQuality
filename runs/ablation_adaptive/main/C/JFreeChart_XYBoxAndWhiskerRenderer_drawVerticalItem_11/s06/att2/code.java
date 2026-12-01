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
    double yyMax = rangeAxis.valueToJava2D(boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue(), dataArea, plot.getRangeAxisEdge());
    double yyMin = rangeAxis.valueToJava2D(boxAndWhiskerData.getMinRegularValue(series, item).doubleValue(), dataArea, plot.getRangeAxisEdge());
    double yyMedian = rangeAxis.valueToJava2D(boxAndWhiskerData.getMedianValue(series, item).doubleValue(), dataArea, plot.getRangeAxisEdge());
    double yyAverage = boxAndWhiskerData.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(boxAndWhiskerData.getMeanValue(series, item).doubleValue(), dataArea, plot.getRangeAxisEdge()) : 0.0;
    double yyQ1Median = rangeAxis.valueToJava2D(boxAndWhiskerData.getQ1Value(series, item).doubleValue(), dataArea, plot.getRangeAxisEdge());
    double yyQ3Median = rangeAxis.valueToJava2D(boxAndWhiskerData.getQ3Value(series, item).doubleValue(), dataArea, plot.getRangeAxisEdge());

    double exactBoxWidth = getBoxWidth();
    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series, exactBoxWidth);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawBoxAndWhisker(g2, xx, yyMax, yyQ3Median, yyMin, yyQ1Median, width, yyMedian, yyAverage, boxAndWhiskerData, series, item, dataArea);

    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    drawOutliers(g2, yOutliers, boxAndWhiskerData, series, item, xx, width, dataArea, rangeAxis, plot.getRangeAxisEdge());

    if (entities != null) {
        addEntity(entities, new Rectangle2D.Double(xx - width / 2, Math.min(yyQ1Median, yyQ3Median), width, Math.abs(yyQ1Median - yyQ3Median)), dataset, series, item, xx, yyAverage);
    }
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
        }
        else if (exactBoxWidth > maxBoxWidth) {
            width = maxBoxWidth;
        }
        else {
            width = exactBoxWidth;
        }
    }
    return width;
}

private void drawBoxAndWhisker(Graphics2D g2, double xx, double yyMax, double yyQ3Median, double yyMin, double yyQ1Median, double width, double yyMedian, double yyAverage, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea) {
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));

    double yyTop = Math.min(yyQ1Median, yyQ3Median);
    double yyHeight = Math.abs(yyQ1Median - yyQ3Median);
    Rectangle2D box = new Rectangle2D.Double(xx - width / 2, yyTop, width, yyHeight);
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);

    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));

    if (boxAndWhiskerData.getMeanValue(series, item) != null) {
        double aRadius = width / 4;
        if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private void drawOutliers(Graphics2D g2, List yOutliers, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, double xx, double width, Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location) {
    double oRadius = width / 3;
    List<Outlier> outliers = new ArrayList<>();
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

    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, oRadius, g2);
        }
        else {
            drawEllipse(point, oRadius, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + width / 4;
        drawHighFarOut(width / 4, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - width / 4;
        drawLowFarOut(width / 4, g2, xx, minAxisValue);
    }
}