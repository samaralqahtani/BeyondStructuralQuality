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
    
    // Calculate positioning
    double xx = calculateXPosition(domainAxis, dataArea, plot, column, row, state);
    
    // Setup graphics
    setupGraphics(g2, row, column);
    
    // Draw main box and whiskers
    Rectangle2D box = drawBoxAndWhiskers(g2, state, dataArea, plot, rangeAxis, 
                                       bawDataset, row, column, xx);
    
    // Draw statistics markers
    drawStatisticsMarkers(g2, state, dataArea, plot, rangeAxis, bawDataset, 
                         row, column, xx);
    
    // Draw outliers
    drawOutliers(g2, state, dataArea, plot, rangeAxis, bawDataset, row, column, xx);
    
    // Handle entity collection
    collectEntityInformation(state, dataset, row, column, box);
}

private double calculateXPosition(CategoryAxis domainAxis, Rectangle2D dataArea, 
                                CategoryPlot plot, int column, int row, 
                                CategoryItemRendererState state) {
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

private void setupGraphics(Graphics2D g2, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);
}

private Rectangle2D drawBoxAndWhiskers(Graphics2D g2, CategoryItemRendererState state,
                                     Rectangle2D dataArea, CategoryPlot plot,
                                     ValueAxis rangeAxis, 
                                     BoxAndWhiskerCategoryDataset dataset,
                                     int row, int column, double xx) {
    RectangleEdge location = plot.getRangeAxisEdge();
    
    Number yQ1 = dataset.getQ1Value(row, column);
    Number yQ3 = dataset.getQ3Value(row, column);
    Number yMax = dataset.getMaxRegularValue(row, column);
    Number yMin = dataset.getMinRegularValue(row, column);
    
    if (yQ1 == null || yQ3 == null || yMax == null || yMin == null) {
        return null;
    }
    
    double yyQ1 = rangeAxis.valueToJava2D(yQ1.doubleValue(), dataArea, location);
    double yyQ3 = rangeAxis.valueToJava2D(yQ3.doubleValue(), dataArea, location);
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double xxmid = xx + state.getBarWidth() / 2.0;

    // Draw the upper shadow
    g2.draw(new Line2D.Double(xxmid, yyMax, xxmid, yyQ3));
    g2.draw(new Line2D.Double(xx, yyMax, xx + state.getBarWidth(), yyMax));

    // Draw the lower shadow
    g2.draw(new Line2D.Double(xxmid, yyMin, xxmid, yyQ1));
    g2.draw(new Line2D.Double(xx, yyMin, xx + state.getBarWidth(), yyMin));

    // Draw the body
    Rectangle2D box = new Rectangle2D.Double(xx, Math.min(yyQ1, yyQ3),
                                           state.getBarWidth(), Math.abs(yyQ1 - yyQ3));
    if (this.fillBox) {
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(box);
    
    return box;
}

private void drawStatisticsMarkers(Graphics2D g2, CategoryItemRendererState state,
                                 Rectangle2D dataArea, CategoryPlot plot,
                                 ValueAxis rangeAxis, 
                                 BoxAndWhiskerCategoryDataset dataset,
                                 int row, int column, double xx) {
    g2.setPaint(this.artifactPaint);
    RectangleEdge location = plot.getRangeAxisEdge();
    
    // Draw mean
    if (this.meanVisible) {
        Number yMean = dataset.getMeanValue(row, column);
        if (yMean != null) {
            double aRadius = state.getBarWidth() / 4;
            double yyAverage = rangeAxis.valueToJava2D(yMean.doubleValue(), 
                                                      dataArea, location);
            
            if ((yyAverage > (dataArea.getMinY() - aRadius))
                    && (yyAverage < (dataArea.getMaxY() + aRadius))) {
                Ellipse2D.Double avgEllipse = new Ellipse2D.Double(
                        xx + aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
                g2.fill(avgEllipse);
                g2.draw(avgEllipse);
            }
        }
    }

    // Draw median
    if (this.medianVisible) {
        Number yMedian = dataset.getMedianValue(row, column);
        if (yMedian != null) {
            double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), 
                                                     dataArea, location);
            g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
        }
    }
}

private void drawOutliers(Graphics2D g2, CategoryItemRendererState state,
                        Rectangle2D dataArea, CategoryPlot plot,
                        ValueAxis rangeAxis, BoxAndWhiskerCategoryDataset dataset,
                        int row, int column, double xx) {
    RectangleEdge location = plot.getRangeAxisEdge();
    double aRadius = state.getBarWidth() / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), 
                                                 dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), 
                                                 dataArea, location) - aRadius;

    g2.setPaint(getItemPaint(row, column));
    
    List<Outlier> outliers = new ArrayList<>();
    OutlierListCollection outlierListCollection = new OutlierListCollection();
    
    List yOutliers = dataset.getOutliers(row, column);
    if (yOutliers != null) {
        processOutliers(yOutliers, dataset, row, column, outliers, 
                       outlierListCollection, rangeAxis, dataArea, location, xx, state);
        
        drawOutlierEllipses(g2, outlierListCollection, state, xx);
        
        // Draw farout indicators
        if (outlierListCollection.isHighFarOut()) {
            drawHighFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, maxAxisValue);
        }
        if (outlierListCollection.isLowFarOut()) {
            drawLowFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, minAxisValue);
        }
    }
}

private void processOutliers(List yOutliers, BoxAndWhiskerCategoryDataset dataset,
                           int row, int column, List<Outlier> outliers,
                           OutlierListCollection outlierListCollection,
                           ValueAxis rangeAxis, Rectangle2D dataArea, 
                           RectangleEdge location, double xx, 
                           CategoryItemRendererState state) {
    double oRadius = state.getBarWidth() / 3;
    
    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        processSingleOutlier(outlier, dataset, row, column, outliers, 
                           outlierListCollection, rangeAxis, dataArea, 
                           location, xx, oRadius);
    }
    
    Collections.sort(outliers);
    
    // Add outliers to collection
    for (Outlier outlier : outliers) {
        outlierListCollection.add(outlier);
    }
}

private void processSingleOutlier(double outlier, BoxAndWhiskerCategoryDataset dataset,
                                int row, int column, List<Outlier> outliers,
                                OutlierListCollection outlierListCollection,
                                ValueAxis rangeAxis, Rectangle2D dataArea,
                                RectangleEdge location, double xx, double oRadius) {
    Number minOutlier = dataset.getMinOutlier(row, column);
    Number maxOutlier = dataset.getMaxOutlier(row, column);
    Number minRegular = dataset.getMinRegularValue(row, column);
    Number maxRegular = dataset.getMaxRegularValue(row, column);
    
    if (outlier > maxOutlier.doubleValue()) {
        outlierListCollection.setHighFarOut(true);
    } else if (outlier < minOutlier.doubleValue()) {
        outlierListCollection.setLowFarOut(true);
    } else if (outlier > maxRegular.doubleValue() || outlier < minRegular.doubleValue()) {
        double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
        outliers.add(new Outlier(xx + state.getBarWidth() / 2.0, yyOutlier, oRadius));
    }
}

private void drawOutlierEllipses(Graphics2D g2, OutlierListCollection outlierListCollection,
                               CategoryItemRendererState state, double xx) {
    double oRadius = state.getBarWidth() / 3;
    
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
}

private void collectEntityInformation(CategoryItemRendererState state,
                                    CategoryDataset dataset,
                                    int row, int column, 
                                    Rectangle2D box) {
    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}