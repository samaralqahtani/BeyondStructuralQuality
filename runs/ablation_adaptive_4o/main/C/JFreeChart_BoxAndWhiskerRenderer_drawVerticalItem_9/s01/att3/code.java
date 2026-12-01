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

    double categoryStart = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double categoryWidth = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - categoryStart;

    double xx = calculateBoxStartPosition(categoryStart, categoryWidth, state, row, getRowCount(), getColumnCount(), dataArea);

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(row, column));

    RectangleEdge location = plot.getRangeAxisEdge();
    drawBoxAndWhiskers(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);

    g2.setPaint(this.artifactPaint);
    drawMean(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);
    drawMedian(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);

    drawOutliers(g2, bawDataset, rangeAxis, dataArea, location, state, xx, row, column);

    collectEntityInfo(state, dataset, row, column, g2, xx, state.getBarWidth());
}

private double calculateBoxStartPosition(double categoryStart, double categoryWidth, CategoryItemRendererState state, int row, int seriesCount, int categoryCount, Rectangle2D dataArea) {
    double xx = categoryStart;
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        double usedWidth = (state.getBarWidth() * seriesCount) + (seriesGap * (seriesCount - 1));
        double offset = (categoryWidth - usedWidth) / 2;
        xx += offset + (row * (state.getBarWidth() + seriesGap));
    } else {
        double offset = (categoryWidth - state.getBarWidth()) / 2;
        xx += offset;
    }
    return xx;
}

private void drawBoxAndWhiskers(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    Number yQ1 = bawDataset.getQ1Value(row, column);
    Number yQ3 = bawDataset.getQ3Value(row, column);
    Number yMax = bawDataset.getMaxRegularValue(row, column);
    Number yMin = bawDataset.getMinRegularValue(row, column);

    if (yQ1 != null && yQ3 != null && yMax != null && yMin != null) {
        double yyQ1 = rangeAxis.valueToJava2D(yQ1.doubleValue(), dataArea, location);
        double yyQ3 = rangeAxis.valueToJava2D(yQ3.doubleValue(), dataArea, location);
        double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
        double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
        double xxMid = xx + state.getBarWidth() / 2.0;

        g2.draw(new Line2D.Double(xxMid, yyMax, xxMid, yyQ3));
        g2.draw(new Line2D.Double(xx, yyMax, xx + state.getBarWidth(), yyMax));
        g2.draw(new Line2D.Double(xxMid, yyMin, xxMid, yyQ1));
        g2.draw(new Line2D.Double(xx, yyMin, xx + state.getBarWidth(), yyMin));

        Shape box = new Rectangle2D.Double(xx, Math.min(yyQ1, yyQ3), state.getBarWidth(), Math.abs(yyQ1 - yyQ3));
        if (this.fillBox) {
            g2.fill(box);
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(box);
    }
}

private void drawMean(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    if (this.meanVisible) {
        Number yMean = bawDataset.getMeanValue(row, column);
        if (yMean != null) {
            double yyMean = rangeAxis.valueToJava2D(yMean.doubleValue(), dataArea, location);
            double aRadius = state.getBarWidth() / 4;
            if ((yyMean > (dataArea.getMinY() - aRadius)) && (yyMean < (dataArea.getMaxY() + aRadius))) {
                Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx + aRadius, yyMean - aRadius, aRadius * 2, aRadius * 2);
                g2.fill(avgEllipse);
                g2.draw(avgEllipse);
            }
        }
    }
}

private void drawMedian(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    if (this.medianVisible) {
        Number yMedian = bawDataset.getMedianValue(row, column);
        if (yMedian != null) {
            double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
            g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
        }
    }
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerCategoryDataset bawDataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, CategoryItemRendererState state, double xx, int row, int column) {
    double oRadius = state.getBarWidth() / 3;
    List outliers = new ArrayList();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    List yOutliers = bawDataset.getOutliers(row, column);
    if (yOutliers != null) {
        processOutliers(yOutliers, bawDataset, rangeAxis, dataArea, location, xx, oRadius, outliers, outlierListCollection, row, column);
        drawOutlierShapes(g2, outlierListCollection, state, oRadius, rangeAxis, dataArea, location, xx);
    }
}

private void processOutliers(List yOutliers, BoxAndWhiskerCategoryDataset bawDataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double oRadius, List outliers, OutlierListCollection outlierListCollection, int row, int column) {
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
            outliers.add(new Outlier(xx + oRadius, yyOutlier, oRadius));
        }
    }
    Collections.sort(outliers);
    for (Object outlier : outliers) {
        outlierListCollection.add((Outlier) outlier);
    }
}

private void drawOutlierShapes(Graphics2D g2, OutlierListCollection outlierListCollection, CategoryItemRendererState state, double oRadius, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx) {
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

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(oRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location));
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(oRadius / 2.0, g2, xx + state.getBarWidth() / 2.0, rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location));
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Graphics2D g2, double xx, double barWidth) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            Shape box = new Rectangle2D.Double(xx, 0, barWidth, 0); // Placeholder for actual box bounds
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}