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

    double xx = domainAxis.valueToJava2D(
            boxAndWhiskerData.getX(series, item).doubleValue(), dataArea,
            plot.getDomainAxisEdge());

    RectangleEdge location = plot.getRangeAxisEdge();
    double yyMax = rangeAxis.valueToJava2D(
            boxAndWhiskerData.getMaxRegularValue(series, item).doubleValue(),
            dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(
            boxAndWhiskerData.getMinRegularValue(series, item).doubleValue(),
            dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(
            boxAndWhiskerData.getMedianValue(series, item).doubleValue(),
            dataArea, location);
    double yyAverage = 0.0;
    if (boxAndWhiskerData.getMeanValue(series, item) != null) {
        yyAverage = rangeAxis.valueToJava2D(
                boxAndWhiskerData.getMeanValue(series, item).doubleValue(),
                dataArea, location);
    }
    double yyQ1Median = rangeAxis.valueToJava2D(
            boxAndWhiskerData.getQ1Value(series, item).doubleValue(),
            dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(
            boxAndWhiskerData.getQ3Value(series, item).doubleValue(),
            dataArea, location);

    double exactBoxWidth = getBoxWidth();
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
        box = new Rectangle2D.Double(xx - width / 2, yyQ3Median, width,
                yyQ1Median - yyQ3Median);
    }
    else {
        box = new Rectangle2D.Double(xx - width / 2, yyQ1Median, width,
                yyQ3Median - yyQ1Median);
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
    g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2,
            yyMedian));

    double aRadius = 0;                 // average radius
    double oRadius = width / 3;    // outlier radius

    // draw average - SPECIAL AIMS REQUIREMENT
    if (boxAndWhiskerData.getMeanValue(series, item) != null) {
        aRadius = width / 4;
        // here we check that the average marker will in fact be visible
        // before drawing it...
        if ((yyAverage > (dataArea.getMinY() - aRadius))
                && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius,
                    yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }

    // draw yOutliers
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(),
            dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(),
            dataArea, location) - aRadius;

    List yOutliers = boxAndWhiskerData.getOutliers(series, item);
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    // From outlier array sort out which are outliers and put these into
    // an arraylist. If there are any farouts, set the flag on the
    // OutlierListCollection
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
            outlierListCollection.add(new Outlier(xx, yyOutlier, oRadius));
        }
        else if (outlier < boxAndWhiskerData.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outlierListCollection.add(new Outlier(xx, yyOutlier, oRadius));
        }
    }

    // draw outliers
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

    // draw farout
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }

    // add an entity for the item...
    if (entities != null) {
        if (box.intersects(dataArea)) {
            addEntity(entities, box, dataset, series, item, xx, yyAverage);
        }
    }

}