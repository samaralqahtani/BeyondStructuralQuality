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

    EntityCollection entities = getEntities(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    double xx = calculateXPosition(boxAndWhiskerData.getX(series, item), domainAxis, dataArea, plot.getDomainAxisEdge());
    double yyMax = calculateYPosition(boxAndWhiskerData.getMaxRegularValue(series, item), rangeAxis, dataArea, plot.getRangeAxisEdge());
    double yyMin = calculateYPosition(boxAndWhiskerData.getMinRegularValue(series, item), rangeAxis, dataArea, plot.getRangeAxisEdge());
    double yyMedian = calculateYPosition(boxAndWhiskerData.getMedianValue(series, item), rangeAxis, dataArea, plot.getRangeAxisEdge());
    double yyAverage = calculateYPosition(boxAndWhiskerData.getMeanValue(series, item), rangeAxis, dataArea, plot.getRangeAxisEdge());
    double yyQ1Median = calculateYPosition(boxAndWhiskerData.getQ1Value(series, item), rangeAxis, dataArea, plot.getRangeAxisEdge());
    double yyQ3Median = calculateYPosition(boxAndWhiskerData.getQ3Value(series, item), rangeAxis, dataArea, plot.getRangeAxisEdge());

    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series, getBoxWidth());

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawBoxAndWhisker(g2, xx, yyMax, yyMin, yyQ1Median, yyQ3Median, yyMedian, width, series, item);

    drawAverage(g2, xx, yyAverage, width, dataArea);

    OutlierListCollection outlierListCollection = createOutlierListCollection(boxAndWhiskerData, series, item, rangeAxis, dataArea, plot.getRangeAxisEdge(), width);

    drawOutliers(g2, outlierListCollection, width);

    drawFarOuts(g2, outlierListCollection, xx, rangeAxis, dataArea, plot.getRangeAxisEdge(), width);

    addEntity(entities, dataArea, dataset, series, item, xx, yyAverage);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double calculateXPosition(Number x, ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edge) {
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, edge);
}

private double calculateYPosition(Number y, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    return y != null ? rangeAxis.valueToJava2D(y.doubleValue(), dataArea, edge) : 0.0;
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

private void drawBoxAndWhisker(Graphics2D g2, double xx, double yyMax, double yyMin, double yyQ1Median, double yyQ3Median, double yyMedian, double width, int series, int item) {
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

private OutlierListCollection createOutlierListCollection(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double width) {
    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    double oRadius = width / 3; // outlier radius

    List<Outlier> outliers = new ArrayList<>();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        if (outlier > boxAndWhiskerData.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < boxAndWhiskerData.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, edge);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        } else if (outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, edge);
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        }
        Collections.sort(outliers);
    }

    for (Outlier outlier : outliers) {
        outlierListCollection.add(outlier);
    }

    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, double width) {
    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, outlier.getRadius(), g2);
        } else {
            drawEllipse(point, outlier.getRadius(), g2);
        }
    }
}

private void drawFarOuts(Graphics2D g2, OutlierListCollection outlierListCollection, double xx, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double width) {
    double aRadius = width / 4; // average radius
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, edge) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, edge) - aRadius;

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void addEntity(EntityCollection entities, Rectangle2D dataArea, XYDataset dataset, int series, int item, double xx, double yyAverage) {
    if (entities != null) {
        Shape box = new Rectangle2D.Double(xx - 1.0, yyAverage - 1.0, 2.0, 2.0);
        if (box.intersects(dataArea)) {
            addEntity(entities, box, dataset, series, item, xx, yyAverage);
        }
    }
}