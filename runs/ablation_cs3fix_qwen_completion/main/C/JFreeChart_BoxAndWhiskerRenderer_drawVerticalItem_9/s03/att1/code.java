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
    
    // Calculate x-position and width
    double xx = calculateXPosition(domainAxis, dataArea, column, row, state);
    RectangleEdge location = plot.getRangeAxisEdge();
    
    // Get all the statistical values
    Number yQ1 = bawDataset.getQ1Value(row, column);
    Number yQ3 = bawDataset.getQ3Value(row, column);
    Number yMax = bawDataset.getMaxRegularValue(row, column);
    Number yMin = bawDataset.getMinRegularValue(row, column);
    
    // Draw the box and whiskers
    Shape box = drawBoxAndWhiskers(g2, state, dataArea, rangeAxis, location, 
                                   xx, yQ1, yQ3, yMax, yMin);
    
    // Draw mean and median
    drawMeanIndicator(g2, state, dataArea, rangeAxis, location, bawDataset, 
                      xx, row, column);
    drawMedianIndicator(g2, state, dataArea, rangeAxis, location, bawDataset, 
                        xx, row, column);
    
    // Draw outliers
    drawOutliers(g2, state, dataArea, rangeAxis, location, bawDataset, 
                 xx, row, column);
    
    // Add entity information
    addEntityInformation(state, dataset, row, column, box);
}

private double calculateXPosition(CategoryAxis domainAxis, 
                                  Rectangle2D dataArea, 
                                  int column, 
                                  int row, 
                                  CategoryItemRendererState state) {
    double categoryEnd = domainAxis.getCategoryEnd(column,
            getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryStart = domainAxis.getCategoryStart(column,
            getColumnCount(), dataArea, plot.getDomainAxisEdge());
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

private Shape drawBoxAndWhiskers(Graphics2D g2, 
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                ValueAxis rangeAxis,
                                RectangleEdge location,
                                double xx,
                                Number yQ1,
                                Number yQ3,
                                Number yMax,
                                Number yMin) {
    
    if (yQ1 == null || yQ3 == null || yMax == null || yMin == null) {
        return null;
    }
    
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);

    double yyQ1 = rangeAxis.valueToJava2D(yQ1.doubleValue(), dataArea, location);
    double yyQ3 = rangeAxis.valueToJava2D(yQ3.doubleValue(), dataArea, location);
    double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
    double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
    double xxmid = xx + state.getBarWidth() / 2.0;

    // draw the upper shadow...
    g2.draw(new Line2D.Double(xxmid, yyMax, xxmid, yyQ3));
    g2.draw(new Line2D.Double(xx, yyMax, xx + state.getBarWidth(), yyMax));

    // draw the lower shadow...
    g2.draw(new Line2D.Double(xxmid, yyMin, xxmid, yyQ1));
    g2.draw(new Line2D.Double(xx, yyMin, xx + state.getBarWidth(), yyMin));

    // draw the body...
    Shape box = new Rectangle2D.Double(xx, Math.min(yyQ1, yyQ3),
            state.getBarWidth(), Math.abs(yyQ1 - yyQ3));
    if (this.fillBox) {
        g2.fill(box);
    }
    g2.setStroke(getItemOutlineStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(box);
    
    return box;
}

private void drawMeanIndicator(Graphics2D g2,
                              CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              ValueAxis rangeAxis,
                              RectangleEdge location,
                              BoxAndWhiskerCategoryDataset bawDataset,
                              double xx,
                              int row,
                              int column) {
    
    g2.setPaint(this.artifactPaint);
    
    if (!this.meanVisible) {
        return;
    }
    
    Number yMean = bawDataset.getMeanValue(row, column);
    if (yMean == null) {
        return;
    }
    
    double yyAverage = rangeAxis.valueToJava2D(yMean.doubleValue(),
            dataArea, location);
    double aRadius = state.getBarWidth() / 4;
    
    if ((yyAverage > (dataArea.getMinY() - aRadius))
            && (yyAverage < (dataArea.getMaxY() + aRadius))) {
        Ellipse2D.Double avgEllipse = new Ellipse2D.Double(
                xx + aRadius, yyAverage - aRadius, aRadius * 2,
                aRadius * 2);
        g2.fill(avgEllipse);
        g2.draw(avgEllipse);
    }
}

private void drawMedianIndicator(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                ValueAxis rangeAxis,
                                RectangleEdge location,
                                BoxAndWhiskerCategoryDataset bawDataset,
                                double xx,
                                int row,
                                int column) {
    
    if (!this.medianVisible) {
        return;
    }
    
    Number yMedian = bawDataset.getMedianValue(row, column);
    if (yMedian == null) {
        return;
    }
    
    double yyMedian = rangeAxis.valueToJava2D(
            yMedian.doubleValue(), dataArea, location);
    g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(),
            yyMedian));
}

private void drawOutliers(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         ValueAxis rangeAxis,
                         RectangleEdge location,
                         BoxAndWhiskerCategoryDataset bawDataset,
                         double xx,
                         int row,
                         int column) {
    
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    
    double aRadius = state.getBarWidth() / 4;
    double maxAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    double oRadius = state.getBarWidth() / 3;
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    List yOutliers = bawDataset.getOutliers(row, column);
    if (yOutliers == null) {
        return;
    }
    
    processOutliers(yOutliers, bawDataset, outlierListCollection, outliers, 
                   rangeAxis, dataArea, location, xx, state, oRadius, row, column);
    
    renderOutlierLists(g2, outlierListCollection, aRadius, xx, state, 
                      maxAxisValue, minAxisValue);
}

private void processOutliers(List yOutliers,
                            BoxAndWhiskerCategoryDataset bawDataset,
                            OutlierListCollection outlierListCollection,
                            List outliers,
                            ValueAxis rangeAxis,
                            Rectangle2D dataArea,
                            RectangleEdge location,
                            double xx,
                            CategoryItemRendererState state,
                            double oRadius,
                            int row,
                            int column) {
    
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
    
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }
}

private void renderOutlierLists(Graphics2D g2,
                               OutlierListCollection outlierListCollection,
                               double aRadius,
                               double xx,
                               CategoryItemRendererState state,
                               double maxAxisValue,
                               double minAxisValue) {
    
    for (Iterator iterator = outlierListCollection.iterator(); iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, state.getBarWidth(), aRadius, g2);
        } else {
            drawEllipse(point, aRadius, g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(aRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, minAxisValue);
    }
}

private void addEntityInformation(CategoryItemRendererState state,
                                 CategoryDataset dataset,
                                 int row,
                                 int column,
                                 Shape box) {
    
    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}