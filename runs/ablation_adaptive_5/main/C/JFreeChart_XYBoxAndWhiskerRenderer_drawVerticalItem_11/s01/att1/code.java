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

    BoxAndWhiskerXYDataset boxData = (BoxAndWhiskerXYDataset) dataset;
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    Number xValue = boxData.getX(series, item);
    Number maxRegularValue = boxData.getMaxRegularValue(series, item);
    Number minRegularValue = boxData.getMinRegularValue(series, item);
    Number medianValue = boxData.getMedianValue(series, item);
    Number meanValue = boxData.getMeanValue(series, item);
    Number q1Value = boxData.getQ1Value(series, item);
    Number q3Value = boxData.getQ3Value(series, item);

    double xx = domainAxis.valueToJava2D(
            xValue.doubleValue(), dataArea, plot.getDomainAxisEdge());
    double yyMax = rangeAxis.valueToJava2D(
            maxRegularValue.doubleValue(), dataArea, rangeAxisEdge);
    double yyMin = rangeAxis.valueToJava2D(
            minRegularValue.doubleValue(), dataArea, rangeAxisEdge);
    double yyMedian = rangeAxis.valueToJava2D(
            medianValue.doubleValue(), dataArea, rangeAxisEdge);
    double yyQ1 = rangeAxis.valueToJava2D(
            q1Value.doubleValue(), dataArea, rangeAxisEdge);
    double yyQ3 = rangeAxis.valueToJava2D(
            q3Value.doubleValue(), dataArea, rangeAxisEdge);

    double width = getBoxWidth();
    if (width <= 0.0) {
        double dataAreaWidth = dataArea.getWidth();
        double calculatedWidth = dataAreaWidth
                / boxData.getItemCount(series) * 4.5 / 7.0;
        double maximumWidth = dataAreaWidth * 0.1;

        if (calculatedWidth < 3.0) {
            width = 3.0;
        }
        else if (calculatedWidth > maximumWidth) {
            width = maximumWidth;
        }
        else {
            width = calculatedWidth;
        }
    }

    double halfWidth = width / 2.0;
    double left = xx - halfWidth;
    double right = xx + halfWidth;

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3));
    g2.draw(new Line2D.Double(left, yyMax, right, yyMax));
    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1));
    g2.draw(new Line2D.Double(left, yyMin, right, yyMin));

    double boxTop = Math.min(yyQ1, yyQ3);
    Rectangle2D box = new Rectangle2D.Double(
            left, boxTop, width, Math.abs(yyQ1 - yyQ3));

    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);

    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(left, yyMedian, right, yyMedian));

    double averageRadius = 0.0;
    double yyAverage = 0.0;
    if (meanValue != null) {
        averageRadius = width / 4.0;
        yyAverage = rangeAxis.valueToJava2D(
                meanValue.doubleValue(), dataArea, rangeAxisEdge);

        if (yyAverage > dataArea.getMinY() - averageRadius
                && yyAverage < dataArea.getMaxY() + averageRadius) {
            Ellipse2D average = new Ellipse2D.Double(
                    xx - averageRadius,
                    yyAverage - averageRadius,
                    averageRadius * 2.0,
                    averageRadius * 2.0);
            g2.fill(average);
            g2.draw(average);
        }
    }

    double outlierRadius = width / 3.0;
    double maxRegular = maxRegularValue.doubleValue();
    double minRegular = minRegularValue.doubleValue();
    double maxOutlier = boxData.getMaxOutlier(series, item).doubleValue();
    double minOutlier = boxData.getMinOutlier(series, item).doubleValue();

    List outliers = new ArrayList();
    OutlierListCollection outlierCollection = new OutlierListCollection();
    List values = boxData.getOutliers(series, item);

    for (int i = 0; i < values.size(); i++) {
        double value = ((Number) values.get(i)).doubleValue();

        if (value > maxOutlier) {
            outlierCollection.setHighFarOut(true);
        }
        else if (value < minOutlier) {
            outlierCollection.setLowFarOut(true);
        }
        else if (value > maxRegular || value < minRegular) {
            double yyOutlier = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(xx, yyOutlier, outlierRadius));
        }
    }

    Collections.sort(outliers);
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        outlierCollection.add((Outlier) iterator.next());
    }

    for (Iterator iterator = outlierCollection.iterator();
            iterator.hasNext();) {
        OutlierList outlierList = (OutlierList) iterator.next();
        Point2D point = outlierList.getAveragedOutlier().getPoint();

        if (outlierList.isMultiple()) {
            drawMultipleEllipse(point, width, outlierRadius, g2);
        }
        else {
            drawEllipse(point, outlierRadius, g2);
        }
    }

    double upperAxisPosition = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double lowerAxisPosition = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;

    if (outlierCollection.isHighFarOut()) {
        drawHighFarOut(averageRadius, g2, xx, upperAxisPosition);
    }
    if (outlierCollection.isLowFarOut()) {
        drawLowFarOut(averageRadius, g2, xx, lowerAxisPosition);
    }

    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}