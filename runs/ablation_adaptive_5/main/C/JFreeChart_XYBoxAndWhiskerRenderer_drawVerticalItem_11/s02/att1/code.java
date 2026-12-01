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

    BoxAndWhiskerXYDataset boxData
            = (BoxAndWhiskerXYDataset) dataset;
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double xx = domainAxis.valueToJava2D(
            boxData.getX(series, item).doubleValue(),
            dataArea, plot.getDomainAxisEdge());

    double yyMax = toJava2D(boxData.getMaxRegularValue(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyMin = toJava2D(boxData.getMinRegularValue(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyMedian = toJava2D(boxData.getMedianValue(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyQ1 = toJava2D(boxData.getQ1Value(series, item),
            rangeAxis, dataArea, rangeAxisEdge);
    double yyQ3 = toJava2D(boxData.getQ3Value(series, item),
            rangeAxis, dataArea, rangeAxisEdge);

    Number average = boxData.getMeanValue(series, item);
    double yyAverage = 0.0;
    if (average != null) {
        yyAverage = toJava2D(average, rangeAxis, dataArea, rangeAxisEdge);
    }

    double width = calculateBoxWidth(dataArea, boxData, series);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
    drawWhiskers(g2, xx, width, yyMin, yyMax, yyQ1, yyQ3);

    Shape box = createBox(xx, width, yyQ1, yyQ3);
    drawBox(g2, box, series, item);

    g2.setPaint(getArtifactPaint());
    drawHorizontalLine(g2, xx, width, yyMedian);

    double averageRadius = drawAverage(
            g2, dataArea, xx, yyAverage, average, width);
    double outlierRadius = width / 3.0;

    OutlierListCollection outliers = collectOutliers(
            boxData, series, item, xx, outlierRadius,
            rangeAxis, dataArea, rangeAxisEdge);
    drawOutliers(g2, outliers, width, outlierRadius);

    double maxAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, rangeAxisEdge)
            + averageRadius;
    double minAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, rangeAxisEdge)
            - averageRadius;
    drawFarOuts(g2, outliers, averageRadius, xx,
            maxAxisValue, minAxisValue);

    EntityCollection entities = getEntityCollection(info);
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyAverage);
    }
}

private double toJava2D(Number value,
                        ValueAxis axis,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {
    return axis.valueToJava2D(value.doubleValue(), dataArea, edge);
}

private double calculateBoxWidth(Rectangle2D dataArea,
                                 BoxAndWhiskerXYDataset dataset,
                                 int series) {
    double configuredWidth = getBoxWidth();
    if (configuredWidth > 0.0) {
        return configuredWidth;
    }

    double dataAreaWidth = dataArea.getWidth();
    double calculatedWidth = dataAreaWidth
            / dataset.getItemCount(series) * 4.5 / 7.0;
    double maximumWidth = dataAreaWidth * 0.1;

    if (calculatedWidth < 3.0) {
        return 3.0;
    }
    if (calculatedWidth > maximumWidth) {
        return maximumWidth;
    }
    return calculatedWidth;
}

private void drawWhiskers(Graphics2D g2,
                          double xx,
                          double width,
                          double yyMin,
                          double yyMax,
                          double yyQ1,
                          double yyQ3) {
    g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3));
    drawHorizontalLine(g2, xx, width, yyMax);

    g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1));
    drawHorizontalLine(g2, xx, width, yyMin);
}

private void drawHorizontalLine(Graphics2D g2,
                                double xx,
                                double width,
                                double yy) {
    double halfWidth = width / 2.0;
    g2.draw(new Line2D.Double(
            xx - halfWidth, yy, xx + halfWidth, yy));
}

private Shape createBox(double xx,
                        double width,
                        double yyQ1,
                        double yyQ3) {
    double top = Math.min(yyQ1, yyQ3);
    double height = Math.abs(yyQ1 - yyQ3);
    return new Rectangle2D.Double(
            xx - width / 2.0, top, width, height);
}

private void drawBox(Graphics2D g2,
                     Shape box,
                     int series,
                     int item) {
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }

    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private double drawAverage(Graphics2D g2,
                           Rectangle2D dataArea,
                           double xx,
                           double yyAverage,
                           Number average,
                           double width) {
    if (average == null) {
        return 0.0;
    }

    double radius = width / 4.0;
    if (yyAverage > dataArea.getMinY() - radius
            && yyAverage < dataArea.getMaxY() + radius) {
        Ellipse2D.Double ellipse = new Ellipse2D.Double(
                xx - radius, yyAverage - radius,
                radius * 2.0, radius * 2.0);
        g2.fill(ellipse);
        g2.draw(ellipse);
    }
    return radius;
}

private OutlierListCollection collectOutliers(
        BoxAndWhiskerXYDataset dataset,
        int series,
        int item,
        double xx,
        double radius,
        ValueAxis rangeAxis,
        Rectangle2D dataArea,
        RectangleEdge rangeAxisEdge) {

    List values = dataset.getOutliers(series, item);
    List outliers = new ArrayList();
    OutlierListCollection result = new OutlierListCollection();

    double maxOutlier = dataset.getMaxOutlier(
            series, item).doubleValue();
    double minOutlier = dataset.getMinOutlier(
            series, item).doubleValue();
    double maxRegular = dataset.getMaxRegularValue(
            series, item).doubleValue();
    double minRegular = dataset.getMinRegularValue(
            series, item).doubleValue();

    for (int i = 0; i < values.size(); i++) {
        double value = ((Number) values.get(i)).doubleValue();

        if (value > maxOutlier) {
            result.setHighFarOut(true);
        }
        else if (value < minOutlier) {
            result.setLowFarOut(true);
        }
        else if (value > maxRegular || value < minRegular) {
            double yy = rangeAxis.valueToJava2D(
                    value, dataArea, rangeAxisEdge);
            outliers.add(new Outlier(xx, yy, radius));
        }
    }

    Collections.sort(outliers);
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        result.add((Outlier) iterator.next());
    }
    return result;
}

private void drawOutliers(Graphics2D g2,
                          OutlierListCollection outliers,
                          double width,
                          double radius) {
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Point2D point = list.getAveragedOutlier().getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, radius, g2);
        }
        else {
            drawEllipse(point, radius, g2);
        }
    }
}

private void drawFarOuts(Graphics2D g2,
                         OutlierListCollection outliers,
                         double radius,
                         double xx,
                         double maxAxisValue,
                         double minAxisValue) {
    if (outliers.isHighFarOut()) {
        drawHighFarOut(radius, g2, xx, maxAxisValue);
    }
    if (outliers.isLowFarOut()) {
        drawLowFarOut(radius, g2, xx, minAxisValue);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}