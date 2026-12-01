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

    double xx = getXCoordinate(boxAndWhiskerData, series, item, domainAxis, dataArea, plot);
    RectangleEdge location = plot.getRangeAxisEdge();

    double[] yValues = getYValues(boxAndWhiskerData, series, item, rangeAxis, dataArea, location);
    double yyMax = yValues[0], yyMin = yValues[1], yyMedian = yValues[2], yyAverage = yValues[3],
           yyQ1Median = yValues[4], yyQ3Median = yValues[5];

    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series);
    drawShadows(g2, xx, yyMax, yyMin, yyQ1Median, yyQ3Median, width);

    Shape box = createBox(xx, yyQ1Median, yyQ3Median, width);
    drawBox(g2, box, series, item);

    drawMedianLine(g2, xx, yyMedian, width);

    drawAverageMarker(g2, yyAverage, xx, width, dataArea);

    OutlierListCollection outlierListCollection = processOutliers(boxAndWhiskerData, series, item, rangeAxis, dataArea, location, xx, width);

    drawOutliers(g2, outlierListCollection, rangeAxis, dataArea, location, xx, width);

    addEntityIfRequired(entities, box, dataset, series, item, xx, yyAverage);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double getXCoordinate(BoxAndWhiskerXYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    Number x = dataset.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double[] getYValues(BoxAndWhiskerXYDataset dataset, int series, int item, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location) {
    Number yMax = dataset.getMaxRegularValue(series, item);
    Number yMin = dataset.getMinRegularValue(series, item);
    Number yMedian = dataset.getMedianValue(series, item);
    Number yAverage = dataset.getMeanValue(series, item);
    Number yQ1Median = dataset.getQ1Value(series, item);
    Number yQ3Median = dataset.getQ3Value(series, item);

    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
    double yyAverage = (yAverage != null) ? rangeAxis.valueToJava2D(yAverage.doubleValue(), dataArea, location) : 0.0;
    double yyQ1Median = rangeAxis.valueToJava2D(yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(yQ3Median.doubleValue(), dataArea, location);

    return new double[]{yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median};
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset dataset, int series) {
    double exactBoxWidth = getBoxWidth();
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaX * 0.1;

    if (exactBoxWidth <= 0.0) {
        int itemCount = dataset.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        return Math.max(3, Math.min(exactBoxWidth, maxBoxWidth));
    }
    return exactBoxWidth;
}

private void drawShadows(Graphics2D g2, double xx, double yyMax, double yyMin, double yyQ1Median, double yyQ3Median, double width) {
    g2.setPaint(getItemPaint(0, 0));
    g2.setStroke(getItemStroke(0, 0));

    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));

    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));
}

private Shape createBox(double xx, double yyQ1Median, double yyQ3Median, double width) {
    return (yyQ1Median > yyQ3Median)
            ? new Rectangle2D.Double(xx - width / 2, yyQ3Median, width, yyQ1Median - yyQ3Median)
            : new Rectangle2D.Double(xx - width / 2, yyQ1Median, width, yyQ3Median - yyQ1Median);
}

private void drawBox(Graphics2D g2, Shape box, int series, int item) {
    if (getFillBox()) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedianLine(Graphics2D g2, double xx, double yyMedian, double width) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));
}

private void drawAverageMarker(Graphics2D g2, double yyAverage, double xx, double width, Rectangle2D dataArea) {
    if (yyAverage > 0) {
        double aRadius = width / 4;
        if (yyAverage > (dataArea.getMinY() - aRadius) && yyAverage < (dataArea.getMaxY() + aRadius)) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private OutlierListCollection processOutliers(BoxAndWhiskerXYDataset dataset, int series, int item, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    List yOutliers = dataset.getOutliers(series, item);
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    double oRadius = width / 3;

    for (Object obj : yOutliers) {
        double outlier = ((Number) obj).doubleValue();
        if (outlier > dataset.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < dataset.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outlierListCollection.add(new Outlier(xx, yyOutlier, oRadius));
        }
    }
    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    double aRadius = width / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext(); ) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, width / 3, g2);
        } else {
            drawEllipse(point, width / 3, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void addEntityIfRequired(EntityCollection entities, Shape box, XYDataset dataset, int series, int item, double xx, double yyAverage) {
    if (entities != null && box.intersects(box.getBounds2D())) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}