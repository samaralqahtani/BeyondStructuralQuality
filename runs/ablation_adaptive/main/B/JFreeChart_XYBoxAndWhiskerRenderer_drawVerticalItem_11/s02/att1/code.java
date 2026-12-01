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

    double xx = calculateXPosition(boxAndWhiskerData, series, item, domainAxis, dataArea, plot);
    double[] yyValues = calculateYValues(boxAndWhiskerData, series, item, rangeAxis, dataArea, plot);
    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawBoxAndWhisker(g2, xx, yyValues, width);
    drawOutliers(g2, boxAndWhiskerData, series, item, xx, width, yyValues, dataArea, plot, rangeAxis, entities);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double calculateXPosition(BoxAndWhiskerXYDataset data, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    Number x = data.getX(series, item);
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double[] calculateYValues(BoxAndWhiskerXYDataset data, int series, int item, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge location = plot.getRangeAxisEdge();
    double[] yyValues = new double[7];
    yyValues[0] = rangeAxis.valueToJava2D(data.getMaxRegularValue(series, item).doubleValue(), dataArea, location);
    yyValues[1] = rangeAxis.valueToJava2D(data.getMinRegularValue(series, item).doubleValue(), dataArea, location);
    yyValues[2] = rangeAxis.valueToJava2D(data.getMedianValue(series, item).doubleValue(), dataArea, location);
    yyValues[3] = data.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(data.getMeanValue(series, item).doubleValue(), dataArea, location) : 0.0;
    yyValues[4] = rangeAxis.valueToJava2D(data.getQ1Value(series, item).doubleValue(), dataArea, location);
    yyValues[5] = rangeAxis.valueToJava2D(data.getQ3Value(series, item).doubleValue(), dataArea, location);
    return yyValues;
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset data, int series, Rectangle2D dataArea) {
    double exactBoxWidth = getBoxWidth();
    double maxBoxWidth = (dataArea.getMaxX() - dataArea.getMinX()) * 0.1;
    if (exactBoxWidth <= 0.0) {
        int itemCount = data.getItemCount(series);
        exactBoxWidth = (dataArea.getMaxX() - dataArea.getMinX()) / itemCount * 4.5 / 7;
        if (exactBoxWidth < 3) {
            return 3;
        } else if (exactBoxWidth > maxBoxWidth) {
            return maxBoxWidth;
        }
    }
    return exactBoxWidth;
}

private void drawBoxAndWhisker(Graphics2D g2, double xx, double[] yyValues, double width) {
    // draw the upper shadow
    g2.draw(new Line2D.Double(xx, yyValues[0], xx, yyValues[5]));
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[0], xx + width / 2, yyValues[0]));

    // draw the lower shadow
    g2.draw(new Line2D.Double(xx, yyValues[1], xx, yyValues[4]));
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[1], xx + width / 2, yyValues[1]));

    // draw the body
    Shape box = createBoxShape(xx, yyValues, width);
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);

    // draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, yyValues[2], xx + width / 2, yyValues[2]));

    // draw average - SPECIAL AIMS REQUIREMENT
    if (yyValues[3] != 0.0) {
        double aRadius = width / 4;
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyValues[3] - aRadius, aRadius * 2, aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private Shape createBoxShape(double xx, double[] yyValues, double width) {
    if (yyValues[4] > yyValues[5]) {
        return new Rectangle2D.Double(xx - width / 2, yyValues[5], width, yyValues[4] - yyValues[5]);
    } else {
        return new Rectangle2D.Double(xx - width / 2, yyValues[4], width, yyValues[5] - yyValues[4]);
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerXYDataset data, int series, int item, double xx, double width, double[] yyValues, Rectangle2D dataArea, XYPlot plot, ValueAxis rangeAxis, EntityCollection entities) {
    double oRadius = width / 3;
    List<Outlier> outliers = new ArrayList<>();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    for (int i = 0; i < data.getOutliers(series, item).size(); i++) {
        double outlier = data.getOutliers(series, item).get(i).doubleValue();
        if (outlier > data.getMaxOutlier(series, item).doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < data.getMinOutlier(series, item).doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > data.getMaxRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, plot.getRangeAxisEdge());
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        } else if (outlier < data.getMinRegularValue(series, item).doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, plot.getRangeAxisEdge());
            outliers.add(new Outlier(xx, yyOutlier, oRadius));
        }
        Collections.sort(outliers);
    }

    for (Outlier outlier : outliers) {
        outlierListCollection.add(outlier);
    }

    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, plot.getRangeAxisEdge()) + width / 4;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, plot.getRangeAxisEdge()) - width / 4;

    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, width, oRadius, g2);
        } else {
            drawEllipse(point, oRadius, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(width / 4, g2, xx, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(width / 4, g2, xx, minAxisValue);
    }

    if (entities != null && createBoxShape(xx, yyValues, width).intersects(dataArea)) {
        addEntity(entities, createBoxShape(xx, yyValues, width), dataset, series, item, xx, yyValues[3]);
    }
}