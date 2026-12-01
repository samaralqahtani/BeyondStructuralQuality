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

    // setup for collecting optional entity info...
    EntityCollection entities = extractEntities(info);

    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    // Extract all data values
    DataValues dataValues = extractDataValues(boxAndWhiskerData, series, item);
    
    // Calculate coordinates
    CoordinateCalculations coords = calculateCoordinates(dataValues, domainAxis, rangeAxis, dataArea, plot);

    // Calculate box dimensions
    BoxDimensions boxDims = calculateBoxDimensions(dataArea, boxAndWhiskerData, series);

    // Set up graphics
    configureGraphics(g2, series, item);

    // Draw shadows and body
    drawShadowsAndBody(g2, coords, boxDims);

    // Draw median line
    drawMedianLine(g2, coords, boxDims);

    // Handle average and outliers
    handleAverageAndOutliers(g2, dataValues, coords, boxDims, rangeAxis, dataArea, entities, dataset, series, item);
}

// Helper methods to break down complexity
private EntityCollection extractEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class DataValues {
    final Number x, yMax, yMin, yMedian, yAverage, yQ1Median, yQ3Median;
    final List yOutliers;
    
    DataValues(Number x, Number yMax, Number yMin, Number yMedian, 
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

private DataValues extractDataValues(BoxAndWhiskerXYDataset dataset, int series, int item) {
    return new DataValues(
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

private static class CoordinateCalculations {
    final double xx, yyMax, yyMin, yyMedian, yyQ1Median, yyQ3Median, yyAverage;
    
    CoordinateCalculations(double xx, double yyMax, double yyMin, double yyMedian, 
                          double yyQ1Median, double yyQ3Median, double yyAverage) {
        this.xx = xx;
        this.yyMax = yyMax;
        this.yyMin = yyMin;
        this.yyMedian = yyMedian;
        this.yyQ1Median = yyQ1Median;
        this.yyQ3Median = yyQ3Median;
        this.yyAverage = yyAverage;
    }
}

private CoordinateCalculations calculateCoordinates(DataValues dataValues, 
                                                   ValueAxis domainAxis, 
                                                   ValueAxis rangeAxis, 
                                                   Rectangle2D dataArea, 
                                                   XYPlot plot) {
    double xx = domainAxis.valueToJava2D(dataValues.x.doubleValue(), dataArea, plot.getDomainAxisEdge());
    RectangleEdge location = plot.getRangeAxisEdge();
    
    double yyMax = rangeAxis.valueToJava2D(dataValues.yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(dataValues.yMin.doubleValue(), dataArea, location);
    double yyMedian = rangeAxis.valueToJava2D(dataValues.yMedian.doubleValue(), dataArea, location);
    double yyQ1Median = rangeAxis.valueToJava2D(dataValues.yQ1Median.doubleValue(), dataArea, location);
    double yyQ3Median = rangeAxis.valueToJava2D(dataValues.yQ3Median.doubleValue(), dataArea, location);
    
    double yyAverage = 0.0;
    if (dataValues.yAverage != null) {
        yyAverage = rangeAxis.valueToJava2D(dataValues.yAverage.doubleValue(), dataArea, location);
    }
    
    return new CoordinateCalculations(xx, yyMax, yyMin, yyMedian, yyQ1Median, yyQ3Median, yyAverage);
}

private static class BoxDimensions {
    final double width;
    final double exactBoxWidth;
    
    BoxDimensions(double width, double exactBoxWidth) {
        this.width = width;
        this.exactBoxWidth = exactBoxWidth;
    }
}

private BoxDimensions calculateBoxDimensions(Rectangle2D dataArea, BoxAndWhiskerXYDataset dataset, int series) {
    double exactBoxWidth = getBoxWidth();
    double width = exactBoxWidth;
    double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
    double maxBoxPercent = 0.1;
    double maxBoxWidth = dataAreaX * maxBoxPercent;
    
    if (exactBoxWidth <= 0.0) {
        int itemCount = dataset.getItemCount(series);
        exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
        if (exactBoxWidth < 3) {
            width = 3;
        } else if (exactBoxWidth > maxBoxWidth) {
            width = maxBoxWidth;
        } else {
            width = exactBoxWidth;
        }
    }
    
    return new BoxDimensions(width, exactBoxWidth);
}

private void configureGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);
}

private void drawShadowsAndBody(Graphics2D g2, CoordinateCalculations coords, BoxDimensions boxDims) {
    double xx = coords.xx;
    double width = boxDims.width;
    
    // draw the upper shadow
    g2.draw(new Line2D.Double(xx, coords.yyMax, xx, coords.yyQ3Median));
    g2.draw(new Line2D.Double(xx - width / 2, coords.yyMax, xx + width / 2, coords.yyMax));

    // draw the lower shadow
    g2.draw(new Line2D.Double(xx, coords.yyMin, xx, coords.yyQ1Median));
    g2.draw(new Line2D.Double(xx - width / 2, coords.yyMin, xx + width / 2, coords.yyMin));
}

private void drawMedianLine(Graphics2D g2, CoordinateCalculations coords, BoxDimensions boxDims) {
    double xx = coords.xx;
    double width = boxDims.width;
    
    // draw median
    g2.setPaint(getArtifactPaint());
    g2.draw(new Line2D.Double(xx - width / 2, coords.yyMedian, xx + width / 2, coords.yyMedian));
}

private void handleAverageAndOutliers(Graphics2D g2, DataValues dataValues, 
                                    CoordinateCalculations coords, BoxDimensions boxDims,
                                    ValueAxis rangeAxis, Rectangle2D dataArea,
                                    EntityCollection entities, XYDataset dataset, 
                                    int series, int item) {
    double xx = coords.xx;
    double width = boxDims.width;
    
    // Draw the box body
    Shape box = createBoxShape(coords, boxDims);
    drawBox(g2, box, series, item);
    
    // draw average - SPECIAL AIMS REQUIREMENT
    drawAverageIfPresent(g2, dataValues.yAverage, coords.yyAverage, xx, width, dataArea);

    // Process and draw outliers
    processAndDrawOutliers(g2, dataValues, coords, boxDims, rangeAxis, dataArea, xx);

    // add an entity for the item...
    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, coords.yyAverage);
    }
}

private Shape createBoxShape(CoordinateCalculations coords, BoxDimensions boxDims) {
    double xx = coords.xx;
    double width = boxDims.width;
    
    if (coords.yyQ1Median > coords.yyQ3Median) {
        return new Rectangle2D.Double(xx - width / 2, coords.yyQ3Median, width,
                coords.yyQ1Median - coords.yyQ3Median);
    } else {
        return new Rectangle2D.Double(xx - width / 2, coords.yyQ1Median, width,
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

private void drawAverageIfPresent(Graphics2D g2, Number yAverage, double yyAverage, 
                                double xx, double width, Rectangle2D dataArea) {
    if (yAverage != null) {
        double aRadius = width / 4;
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
}

private void processAndDrawOutliers(Graphics2D g2, DataValues dataValues,
                                   CoordinateCalculations coords, BoxDimensions boxDims,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, double xx) {
    double oRadius = width / 3;
    double aRadius = (dataValues.yAverage != null) ? width / 4 : 0;
    
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    // Identify outliers
    for (int i = 0; i < dataValues.yOutliers.size(); i++) {
        double outlier = ((Number) dataValues.yOutliers.get(i)).doubleValue();
        processOutlier(outlier, dataValues, outliers, outlierListCollection, rangeAxis, dataArea, xx, oRadius);
    }
    Collections.sort(outliers);

    // Add outliers to collection
    for (Object outlierObj : outliers) {
        outlierListCollection.add((Outlier) outlierObj);
    }

    // Draw outliers
    drawOutliers(g2, outlierListCollection, oRadius, width);

    // Draw farouts
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, plot.getRangeAxisEdge()) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, plot.getRangeAxisEdge()) - aRadius;
    
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius, g2, xx, maxAxisValue);
    }
    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius, g2, xx, minAxisValue);
    }
}

private void processOutlier(double outlier, DataValues dataValues, List outliers,
                           OutlierListCollection outlierListCollection, 
                           ValueAxis rangeAxis, Rectangle2D dataArea, double xx, double oRadius) {
    if (outlier > dataValues.yMax.doubleValue()) {
        outlierListCollection.setHighFarOut(true);
    } else if (outlier < dataValues.yMin.doubleValue()) {
        outlierListCollection.setLowFarOut(true);
    } else if (outlier > dataValues.yMax.doubleValue() || outlier < dataValues.yMin.doubleValue()) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, plot.getRangeAxisEdge());
        outliers.add(new Outlier(xx, yyOutlier, oRadius));
    }
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, 
                         double oRadius, double width) {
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
}