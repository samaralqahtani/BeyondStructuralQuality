public void drawVerticalItem(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryPlot plot,
                             CategoryAxis domainAxis,
                             ValueAxis rangeAxis,
                             CategoryDataset dataset,
                             int row,
                             int column) {

    BoxAndWhiskerCategoryDataset bawDataset
            = (BoxAndWhiskerCategoryDataset) dataset;

    double xx = calculateXPosition(domainAxis, dataArea, plot, column, row, state);
    
    RectangleEdge location = plot.getRangeAxisEdge();

    // Draw box and whiskers
    Shape box = drawBoxAndWhiskers(g2, dataArea, rangeAxis, bawDataset, 
                                   row, column, xx, state, location);

    // Draw artifacts (mean, median, outliers)
    drawArtifacts(g2, dataArea, rangeAxis, bawDataset, row, column, 
                  xx, state, location, box);

    // Collect entity information
    collectEntityInfo(state, dataset, row, column, box);
}

private double calculateXPosition(CategoryAxis domainAxis, 
                                  Rectangle2D dataArea, 
                                  CategoryPlot plot,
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
        // offset the start of the boxes if the total width used is smaller
        // than the category width
        double offset = (categoryWidth - usedWidth) / 2;
        xx = xx + offset + (row * (state.getBarWidth() + seriesGap));
    }
    else {
        // offset the start of the box if the box width is smaller than the
        // category width
        double offset = (categoryWidth - state.getBarWidth()) / 2;
        xx = xx + offset;
    }
    
    return xx;
}

private Shape drawBoxAndWhiskers(Graphics2D g2,
                                Rectangle2D dataArea,
                                ValueAxis rangeAxis,
                                BoxAndWhiskerCategoryDataset bawDataset,
                                int row,
                                int column,
                                double xx,
                                CategoryItemRendererState state,
                                RectangleEdge location) {
    
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    Stroke s = getItemStroke(row, column);
    g2.setStroke(s);

    Number yQ1 = bawDataset.getQ1Value(row, column);
    Number yQ3 = bawDataset.getQ3Value(row, column);
    Number yMax = bawDataset.getMaxRegularValue(row, column);
    Number yMin = bawDataset.getMinRegularValue(row, column);
    
    if (yQ1 == null || yQ3 == null || yMax == null || yMin == null) {
        return null;
    }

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

private void drawArtifacts(Graphics2D g2,
                          Rectangle2D dataArea,
                          ValueAxis rangeAxis,
                          BoxAndWhiskerCategoryDataset bawDataset,
                          int row,
                          int column,
                          double xx,
                          CategoryItemRendererState state,
                          RectangleEdge location,
                          Shape box) {
    
    double aRadius = state.getBarWidth() / 4; // average radius
    
    g2.setPaint(this.artifactPaint);

    // draw mean - SPECIAL AIMS REQUIREMENT...
    if (this.meanVisible) {
        drawMean(g2, dataArea, rangeAxis, bawDataset, row, column, 
                 xx, state, location, aRadius);
    }

    // draw median...
    if (this.medianVisible) {
        drawMedian(g2, dataArea, rangeAxis, bawDataset, row, column, 
                   xx, state, location);
    }

    // draw outliers
    drawOutliers(g2, dataArea, rangeAxis, bawDataset, row, column, 
                 xx, state, location, aRadius);
}

private void drawMean(Graphics2D g2,
                     Rectangle2D dataArea,
                     ValueAxis rangeAxis,
                     BoxAndWhiskerCategoryDataset bawDataset,
                     int row,
                     int column,
                     double xx,
                     CategoryItemRendererState state,
                     RectangleEdge location,
                     double aRadius) {
    
    Number yMean = bawDataset.getMeanValue(row, column);
    if (yMean != null) {
        double yyAverage = rangeAxis.valueToJava2D(yMean.doubleValue(),
                dataArea, location);
        // here we check that the average marker will in fact be
        // visible before drawing it...
        if ((yyAverage > (dataArea.getMinY() - aRadius))
                && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(
                    xx + aRadius, yyAverage - aRadius, aRadius * 2,
                    aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private void drawMedian(Graphics2D g2,
                       Rectangle2D dataArea,
                       ValueAxis rangeAxis,
                       BoxAndWhiskerCategoryDataset bawDataset,
                       int row,
                       int column,
                       double xx,
                       CategoryItemRendererState state,
                       RectangleEdge location) {
    
    Number yMedian = bawDataset.getMedianValue(row, column);
    if (yMedian != null) {
        double yyMedian = rangeAxis.valueToJava2D(
                yMedian.doubleValue(), dataArea, location);
        g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(),
                yyMedian));
    }
}

private void drawOutliers(Graphics2D g2,
                         Rectangle2D dataArea,
                         ValueAxis rangeAxis,
                         BoxAndWhiskerCategoryDataset bawDataset,
                         int row,
                         int column,
                         double xx,
                         CategoryItemRendererState state,
                         RectangleEdge location,
                         double aRadius) {
    
    double maxAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getUpperBound(), dataArea, location) + aRadius;
    double minAxisValue = rangeAxis.valueToJava2D(
            rangeAxis.getLowerBound(), dataArea, location) - aRadius;

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);

    // draw outliers
    double oRadius = state.getBarWidth() / 3;    // outlier radius
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection
            = new OutlierListCollection();

    // From outlier array sort out which are outliers and put these into a
    // list If there are any farouts, set the flag on the
    // OutlierListCollection
    List yOutliers = bawDataset.getOutliers(row, column);
    if (yOutliers != null) {
        processOutliers(yOutliers, bawDataset, row, column, outliers, 
                        outlierListCollection, rangeAxis, dataArea, location, 
                        xx, state, oRadius);
        
        renderOutliers(g2, outlierListCollection, oRadius, state, xx);

        // draw farout indicators
        if (outlierListCollection.isHighFarOut()) {
            drawHighFarOut(aRadius / 2.0, g2,
                    xx + state.getBarWidth() / 2.0, maxAxisValue);
        }

        if (outlierListCollection.isLowFarOut()) {
            drawLowFarOut(aRadius / 2.0, g2,
                    xx + state.getBarWidth() / 2.0, minAxisValue);
        }
    }
}

private void processOutliers(List yOutliers,
                            BoxAndWhiskerCategoryDataset bawDataset,
                            int row,
                            int column,
                            List outliers,
                            OutlierListCollection outlierListCollection,
                            ValueAxis rangeAxis,
                            Rectangle2D dataArea,
                            RectangleEdge location,
                            double xx,
                            CategoryItemRendererState state,
                            double oRadius) {
    
    for (int i = 0; i < yOutliers.size(); i++) {
        double outlier = ((Number) yOutliers.get(i)).doubleValue();
        Number minOutlier = bawDataset.getMinOutlier(row, column);
        Number maxOutlier = bawDataset.getMaxOutlier(row, column);
        Number minRegular = bawDataset.getMinRegularValue(row, column);
        Number maxRegular = bawDataset.getMaxRegularValue(row, column);
        double yyOutlier;
        
        if (outlier > maxOutlier.doubleValue()) {
            outlierListCollection.setHighFarOut(true);
        }
        else if (outlier < minOutlier.doubleValue()) {
            outlierListCollection.setLowFarOut(true);
        }
        else if (outlier > maxRegular.doubleValue()) {
            yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outliers.add(new Outlier(xx + state.getBarWidth() / 2.0,
                    yyOutlier, oRadius));
        }
        else if (outlier < minRegular.doubleValue()) {
            yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
            outliers.add(new Outlier(xx + state.getBarWidth() / 2.0,
                    yyOutlier, oRadius));
        }
    }
    Collections.sort(outliers);
    
    // Process outliers. Each outlier is either added to the
    // appropriate outlier list or a new outlier list is made
    for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
        Outlier outlier = (Outlier) iterator.next();
        outlierListCollection.add(outlier);
    }
}

private void renderOutliers(Graphics2D g2,
                           OutlierListCollection outlierListCollection,
                           double oRadius,
                           CategoryItemRendererState state,
                           double xx) {
    
    for (Iterator iterator = outlierListCollection.iterator();
             iterator.hasNext();) {
        OutlierList list = (OutlierList) iterator.next();
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, state.getBarWidth(), oRadius, g2);
        }
        else {
            drawEllipse(point, oRadius, g2);
        }
    }
}

private void collectEntityInfo(CategoryItemRendererState state,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              Shape box) {
    
    // collect entity and tool tip information...
    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}