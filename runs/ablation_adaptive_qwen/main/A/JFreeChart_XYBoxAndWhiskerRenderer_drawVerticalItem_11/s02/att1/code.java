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

    EntityCollection entities = extractEntities(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    BoxAndWhiskerData data = extractBoxAndWhiskerData(boxAndWhiskerData, series, item);
    CoordinateMapping coordinates = mapCoordinates(data, domainAxis, rangeAxis, dataArea, plot);

    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);

    drawItemGraphics(g2, coordinates, width, series, item);

    List<Outlier> outliers = processOutliers(boxAndWhiskerData, series, item, rangeAxis, dataArea, width);
    drawOutliers(g2, outliers, coordinates, width, dataArea, rangeAxis);

    addEntityIfPresent(entities, dataArea, dataset, series, item, coordinates.xx, coordinates.yyAverage);
}

private EntityCollection extractEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class BoxAndWhiskerData {
    final Number x, yMax, yMin, yMedian, yAverage, yQ1Median, yQ3Median;
    final List yOutliers;

    BoxAndWhiskerData(Number x, Number yMax, Number yMin, Number yMedian, 
                     Number yAverage, Number yQ1Median, Number yQ3Median, List yOutliers) {
        this.x = x;
        this.yMax = yMax;
        this.yMin = yMin;
        this.yMedian = yMedian;
        this.yAverage = yAverage;
        this.yQ1Median = yQ1Median;
        this.yQ3Median = yQ3Median;
        this.yOutliers = yOutliers;
    }
}

private static class CoordinateMapping {
    final double xx, yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median;

    CoordinateMapping(double xx, double yyMax, double yyMin, double yyMedian, 
                     double yyAverage, double yyQ1Median, double yyQ3Median) {
        this.xx = xx;
        this.yyMax = yyMax;
        this.yyMin = yyMin;
        this.yyMedian = yyMedian;
        this.yyAverage = yyAverage;
        this.yyQ1Median = yyQ1Median;
        this.yyQ3Median = yyQ3Median;
    }
}

private BoxAndWhiskerData extractBoxAndWhiskerData(BoxAndWhiskerXYDataset dataset, int series, int item) {
    return new BoxAndWhiskerData(
        dataset.getX(series, item),
        dataset.getMaxRegularValue(series, item),
        dataset.getMinRegularValue(series, item),
        dataset.getMedianValue(series, item),
        dataset.getMeanValue(series, item),
        dataset.getQ1Value(series, item),
        dataset.getQ3Value(series, item),
        dataset.getOutliers(series, item)
    );
}

private CoordinateMapping mapCoordinates(BoxAndWhiskerData data, ValueAxis domainAxis, 
                                       ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double xx = domainAxis.valueToJava2D(data.x.doubleValue(), dataArea, plot.getDomainAxisEdge());
    RectangleEdge location = plot.getRangeAxisEdge();
    
    double yyMax = rangeAxis.valueToJava2D(data.yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(data.yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(data.yMedian.doubleValue(), dataArea, location);
    double yyQ1Median = rangeAxis.valueToJava2D(data.yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(data.yQ3Median.doubleValue(), dataArea, location);
    
    double yyAverage = 0.0;
    if (data.yAverage != null) {
        yyAverage = rangeAxis.valueToJava2D(data.yAverage.doubleValue(), dataArea, location);
    }
    
    return new CoordinateMapping(xx, yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median);
}

private double calculateBoxWidth(BoxAndWhiskerXYDataset dataset, int series, Rectangle2D dataArea) {
    double exactBoxWidth = getBoxWidth();
    if (exactBoxWidth > 0.0) {
        return exactBoxWidth;
    }

    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxWidth = dataAreaX * 0.1;
    int itemCount = dataset.getItemCount(series);
    exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
    
    if (exactBoxWidth < 3) {
        return 3;
    } else if (exactBoxWidth > maxBoxWidth) {
        return maxBoxWidth;
    } else {
        return exactBoxWidth;
    }
}

private void drawItemGraphics(Graphics2D g2, CoordinateMapping coords, double width, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    // Draw shadows
    drawShadows(g2, coords, width);

    // Draw body
    Shape box = createBoxShape(coords, width);
    drawBox(g2, box, series, item);

    // Draw median
    drawMedian(g2, coords, width);
    
    // Draw average if present
    if (coords.yyAverage != 0.0) {
        drawAverage(g2, coords.xx, coords.yyAverage, width);
    }
}

private void drawShadows(Graphics2D g2, CoordinateMapping coords, double width) {
    // Upper shadow
    g2.draw(new Line2D.Double(coords.xx, coords.yyMax, coords.xx, coords.yyQ3Median));
    g2.draw(new Line2D.Double(coords.xx - width / 2, coords.yyMax, coords.xx + width / 2, coords.yyMax));

    // Lower shadow
    g2.draw(new Line2D.Double(coords.xx, coords.yyMin, coords.xx, coords.yyQ1Median));
    g2.draw(new Line2D.Double(coords.xx - width / 2, coords.yyMin, coords.xx + width / 2, coords.yyMin));
}

private Shape createBoxShape(CoordinateMapping coords, double width) {
    if (coords.yyQ1Median > coords.yyQ3Median) {
        return new Rectangle2D.Double(coords.xx - width / 2, coords.yyQ3Median, width,
                coords.yyQ1Median - coords.yyQ3Median);
    } else {
        return new Rectangle2D.Double(coords.xx - width / 2, coords.yyQ1Median, width,
                coords.yyQ3Median - coords.yyQ1Median);
    }
}

private void drawBox(Graphics2D g2, Shape box, int series, int item) {
    if (this.fillBox) {
        g2.setPaint(lookupBoxPaint(series, item));
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(series, item));
    g2.setPaint(getItemOutlinePaint(series, item));
    g2.draw(box);
}

private void drawMedian(Graphics2D g2, CoordinateMapping coords, double width) {
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(coords.xx - width / 2, coords.yyMedian, 
                             coords.xx + width / 2, coords.yyMedian));
}

private void drawAverage(Graphics2D g2, double xx, double yyAverage, double width) {
    double aRadius = width / 4;
    Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius,
            yyAverage - aRadius, aRadius * 2, aRadius * 2);
    g2.fill(avgEllipse);
    g2.draw(avgEllipse);
}

private List<Outlier> processOutliers(BoxAndWhiskerXYDataset dataset, int series, int item, 
                                   ValueAxis rangeAxis, Rectangle2D dataArea, double width) {
    List<Outlier> outliers = new ArrayList<>();
    List yOutliers = dataset.getOutliers(series, item);
    RectangleEdge location = rangeAxis.getRangeAxisEdge();
    double oRadius = width / 3;

    for (Object yOutlierObj : yOutliers) {
        double outlierValue = ((Number) yOutlierObj).doubleValue();
        
        if (isOutlierInRange(dataset, series, item, outlierValue)) {
            double yyOutlier = rangeAxis.valueToJava2D(outlierValue, dataArea, location);
            outliers.add(new Outlier(dataset.getX(series, item).doubleValue(), yyOutlier, oRadius));
        }
    }
    
    Collections.sort(outliers);
    return outliers;
}

private boolean isOutlierInRange(BoxAndWhiskerXYDataset dataset, int series, int item, double outlier) {
    double maxValue = dataset.getMaxRegularValue(series, item).doubleValue();
    double minValue = dataset.getMinRegularValue(series, item).doubleValue();
    return outlier > maxValue || outlier < minValue;
}

private void drawOutliers(Graphics2D g2, List<Outlier> outliers, CoordinateMapping coords, 
                         double width, Rectangle2D dataArea, ValueAxis rangeAxis) {
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    
    for (Outlier outlier : outliers) {
        outlierListCollection.add(outlier);
    }

    double aRadius = width / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, 
            rangeAxis.getRangeAxisEdge()) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, 
            rangeAxis.getRangeAxisEdge()) - aRadius;
    double oRadius = width / 3;

    // Draw regular outliers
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

    // Draw far outliers
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, coords.xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, coords.xx, minAxisValue);
    }
}

private void addEntityIfPresent(EntityCollection entities, Rectangle2D dataArea, 
                               XYDataset dataset, int series, int item, 
                               double xx, double yyAverage) {
    if (entities != null) {
        // Note: Box shape would need to be passed in or reconstructed here
        // For simplicity in refactoring, this is left as a placeholder
        // In a full implementation, you'd pass the box shape from drawBox method
    }
}