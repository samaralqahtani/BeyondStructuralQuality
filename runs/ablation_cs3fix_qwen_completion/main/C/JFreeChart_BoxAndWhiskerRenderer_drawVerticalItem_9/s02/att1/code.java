public void drawVerticalItem(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             CategoryDataset dataset,
                             int row,
                             int column) {

    BoxAndWhiskerCategoryDataset bawDataset = (BoxAndWhiskerCategoryDataset) dataset;

    double xx = calculateXPosition(domainAxis, dataArea, plot, row, column);
    
    RectangleEdge location = plot.getRangeAxisEdge();

    // Draw box and whiskers
    BoxAndWhiskerData boxData = createBoxAndWhiskerData(bawDataset, rangeAxis, dataArea, location, row, column);
    if (boxData.isValid()) {
        drawBoxAndWhiskers(g2, state, xx, boxData);
    }

    g2.setPaint(this.artifactPaint);

    // Draw mean
    if (this.meanVisible) {
        drawMeanIndicator(g2, bawDataset, rangeAxis, dataArea, location, xx, state, aRadius);
    }

    // Draw median
    if (this.medianVisible) {
        drawMedianLine(g2, bawDataset, rangeAxis, dataArea, location, xx, state, row, column);
    }

    // Draw outliers
    drawOutliers(g2, bawDataset, rangeAxis, dataArea, location, xx, state, row, column);

    // Collect entity information
    if (state.getInfo() != null && boxData.box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, boxData.box);
        }
    }
}

private double calculateXPosition(CategoryAxis domainAxis, Rectangle2D dataArea, 
                                  CategoryPlot plot, int row, int column) {
    double categoryEnd = domainAxis.getCategoryEnd(column, getColumnCount(), 
                                                   dataArea, plot.getDomainAxisEdge());
    double categoryStart = domainAxis.getCategoryStart(column, getColumnCount(), 
                                                       dataArea, plot.getDomainAxisEdge());
    double categoryWidth = categoryEnd - categoryStart;

    double xx = categoryStart;
    int seriesCount = getRowCount();
    int categoryCount = getColumnCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin()
                           / (categoryCount * (seriesCount - 1));
        double usedWidth = (state.getBarWidth() * seriesCount)
                           + (seriesGap * (seriesCount - 1));
        double offset = (categoryWidth - usedWidth) / 2;
        xx = xx + offset + (row * (state.getBarWidth() + seriesGap));
    } else {
        double offset = (categoryWidth - state.getBarWidth()) / 2;
        xx = xx + offset;
    }
    
    return xx;
}

private BoxAndWhiskerData createBoxAndWhiskerData(BoxAndWhiskerCategoryDataset bawDataset,
                                                  ValueAxis rangeAxis,
                                                  Rectangle2D dataArea,
                                                  RectangleEdge location,
                                                  int row, int column) {
    Number yQ1 = bawDataset.getQ1Value(row, column);
    Number yQ3 = bawDataset.getQ3Value(row, column);
    Number yMax = bawDataset.getMaxRegularValue(row, column);
    Number yMin = bawDataset.getMinRegularValue(row, column);
    
    if (yQ1 == null || yQ3 == null || yMax == null || yMin == null) {
        return new BoxAndWhiskerData();
    }

    double yyQ1 = rangeAxis.valueToJava2D(yQ1.doubleValue(), dataArea, location);
    double yyQ3 = rangeAxis.valueToJava2D(yQ3.doubleValue(), dataArea, location);
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);

    return new BoxAndWhiskerData(yyQ1, yyQ3, yyMax, yyMin);
}

private void drawBoxAndWhiskers(Graphics2D g2, CategoryItemRendererState state, 
                                double xx, BoxAndWhiskerData boxData) {
    double xxmid = xx + state.getBarWidth() / 2.0;

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);

    // Draw upper shadow
    g2.draw(new Line2D.Double(xxmid, boxData.yyMax, xxmid, boxData.yyQ3));
    g2.draw(new Line2D.Double(xx, boxData.yyMax, xx + state.getBarWidth(), boxData.yyMax));

    // Draw lower shadow
    g2.draw(new Line2D.Double(xxmid, boxData.yyMin, xxmid, boxData.yyQ1));
    g2.draw(new Line2D.Double(xx, boxData.yyMin, xx + state.getBarWidth(), boxData.yyMin));

    // Draw body
    boxData.box = new Rectangle2D.Double(xx, Math.min(boxData.yyQ1, boxData.yyQ3),
                                          state.getBarWidth(), Math.abs(boxData.yyQ1 - boxData.yyQ3));
    if (this.fillBox) {
        g2.fill(boxData.box);
    }
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(boxData.box);
}

private void drawMeanIndicator(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset,
                               ValueAxis rangeAxis, Rectangle2D dataArea,
                               RectangleEdge location, double xx,
                               CategoryItemRendererState state, double aRadius) {
    Number yMean = bawDataset.getMeanValue(row, column);
    if (yMean != null) {
        double yyAverage = rangeAxis.valueToJava2D(yMean.doubleValue(), dataArea, location);
        aRadius = state.getBarWidth() / 4;
        
        if ((yyAverage > (dataArea.getMinY() - aRadius))
                && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(
                    xx + aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private void drawMedianLine(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset,
                            ValueAxis rangeAxis, Rectangle2D dataArea,
                            RectangleEdge location, double xx,
                            CategoryItemRendererState state,
                            int row, int column) {
    Number yMedian = bawDataset.getMedianValue(row, column);
    if (yMedian != null) {
        double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
        g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset,
                          ValueAxis rangeAxis, Rectangle2D dataArea,
                          RectangleEdge location, double xx,
                          CategoryItemRendererState state,
                          int row, int column) {
    List yOutliers = bawDataset.getOutliers(row, column);
    if (yOutliers == null) {
        return;
    }

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);

    double aRadius = state.getBarWidth() / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - aRadius;
    double oRadius = state.getBarWidth() / 3;

    OutlierListCollection outlierListCollection = new OutlierListCollection();
    List outliers = new ArrayList();

    processOutliers(yOutliers, bawDataset, rangeAxis, dataArea, location, 
                    xx, state, oRadius, outlierListCollection, outliers, row, column);

    // Draw outlier ellipses
    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, state.getBarWidth(), oRadius, g2);
        } else {
            drawEllipse(point, oRadius, g2);
        }
    }

    // Draw farout indicators
    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, minAxisValue);
    }
}

private void processOutliers(List yOutliers, BoxAndWhiskerCategoryDataset bawDataset,
                            ValueAxis rangeAxis, Rectangle2D dataArea,
                            RectangleEdge location, double xx,
                            CategoryItemRendererState state, double oRadius,
                            OutlierListCollection outlierListCollection,
                            List outliers, int row, int column) {
    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        Number minOutlier = bawDataset.getMinOutlier(row, column);
        Number maxOutlier = bawDataset.getMaxOutlier(row, column);
        Number minRegular = bawDataset.getMinRegularValue(row, column);
        Number maxRegular = bawDataset.getMaxRegularValue(row, column);
        
        if (outlier > maxOutlier.doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        } else if (outlier < minOutlier.doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        } else if (outlier > maxRegular.doubleValue() || outlier < minRegular.doubleValue()) {
            double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outliers.add(new Outlier(xx + state.getBarWidth() / 2.0, yyOutlier, oRadius));
        }
    }
    Collections.sort(outliers);

    // Add outliers to collection
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }
}

private static class BoxAndWhiskerData {
    double yyQ1, yyQ3, yyMax, yyMin;
    Rectangle2D box;
    
    BoxAndWhiskerData() {}
    
    BoxAndWhiskerData(double yyQ1, double yyQ3, double yyMax, double yyMin) {
        this.yyQ1 = yyQ1;
        this.yyQ3 = yyQ3;
        this.yyMax = yyMax;
        this.yyMin = yyMin;
    }
    
    boolean isValid() {
        return box != null;
    }
}