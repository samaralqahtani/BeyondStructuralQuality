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
    double xx = calculateBoxPosition(categoryStart, state, dataArea, row, getColumnCount());

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));

    RectangleEdge location = plot.getRangeAxisEdge();

    Shape box = drawBoxAndWhisker(bawDataset, g2, dataArea, location, xx, state, row, column);

    g2.setPaint(this.artifactPaint);

    if (this.meanVisible) {
        drawMeanMarker(bawDataset, g2, dataArea, location, xx, state, row, column);
    }

    if (this.medianVisible) {
        drawMedianMarker(bawDataset, g2, dataArea, location, xx, state, row, column);
    }

    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location);
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location);

    g2.setPaint(getItemPaint(row, column));

    OutlierListCollection outlierListCollection = createOutlierListCollection(bawDataset, dataArea, location, xx, state, row, column);
    drawOutliers(g2, outlierListCollection, state.getBarWidth());

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(g2, xx + state.getBarWidth() / 2.0, maxAxisValue);
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(g2, xx + state.getBarWidth() / 2.0, minAxisValue);
    }

    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}

private double calculateBoxPosition(double categoryStart, CategoryItemRendererState state, Rectangle2D dataArea, int row, int categoryCount) {
    double categoryWidth = domainAxis.getCategoryEnd(column, categoryCount, dataArea, plot.getDomainAxisEdge()) - categoryStart;
    double xx = categoryStart;
    int seriesCount = getRowCount();

    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        double usedWidth = (state.getBarWidth() * seriesCount) + (seriesGap * (seriesCount - 1));
        double offset = (categoryWidth - usedWidth) / 2;
        xx = xx + offset + (row * (state.getBarWidth() + seriesGap));
    } else {
        double offset = (categoryWidth - state.getBarWidth()) / 2;
        xx = xx + offset;
    }

    return xx;
}

private Shape drawBoxAndWhisker(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, Rectangle2D dataArea, RectangleEdge location, double xx, CategoryItemRendererState state, int row, int column) {
    Number yQ1 = bawDataset.getQ1Value(row, column);
    Number yQ3 = bawDataset.getQ3Value(row, column);
    Number yMax = bawDataset.getMaxRegularValue(row, column);
    Number yMin = bawDataset.getMinRegularValue(row, column);
    Shape box = null;

    if (yQ1 != null && yQ3 != null && yMax != null && yMin != null) {
        double yyQ1 = rangeAxis.valueToJava2D(yQ1.doubleValue(), dataArea, location);
        double yyQ3 = rangeAxis.valueToJava2D(yQ3.doubleValue(), dataArea, location);
        double yyMax = rangeAxis.valueToJava2D(yMax.doubleValue(), dataArea, location);
        double yyMin = rangeAxis.valueToJava2D(yMin.doubleValue(), dataArea, location);
        double xxmid = xx + state.getBarWidth() / 2.0;

        g2.draw(new Line2D.Double(xxmid, yyMax, xxmid, yyQ3));
        g2.draw(new Line2D.Double(xx, yyMax, xx + state.getBarWidth(), yyMax));

        g2.draw(new Line2D.Double(xxmid, yyMin, xxmid, yyQ1));
        g2.draw(new Line2D.Double(xx, yyMin, xx + state.getBarWidth(), yyMin));

        box = new Rectangle2D.Double(xx, Math.min(yyQ1, yyQ3), state.getBarWidth(), Math.abs(yyQ1 - yyQ3));
        if (this.fillBox) {
            g2.fill(box);
        }
        g2.setStroke(getItemOutlineStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(box);
    }

    return box;
}

private void drawMeanMarker(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, Rectangle2D dataArea, RectangleEdge location, double xx, CategoryItemRendererState state, int row, int column) {
    Number yMean = bawDataset.getMeanValue(row, column);
    if (yMean != null) {
        double yyAverage = rangeAxis.valueToJava2D(yMean.doubleValue(), dataArea, location);
        double aRadius = state.getBarWidth() / 4;
        if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx + aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private void drawMedianMarker(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, Rectangle2D dataArea, RectangleEdge location, double xx, CategoryItemRendererState state, int row, int column) {
    Number yMedian = bawDataset.getMedianValue(row, column);
    if (yMedian != null) {
        double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
        g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
    }
}

private OutlierListCollection createOutlierListCollection(BoxAndWhiskerCategoryDataset bawDataset, Rectangle2D dataArea, RectangleEdge location, double xx, CategoryItemRendererState state, int row, int column, double oRadius) {
    List<Outlier> outliers = new ArrayList<>();
    OutlierListCollection outlierListCollection = new OutlierListCollection();

    List yOutliers = bawDataset.getOutliers(row, column);
    if (yOutliers != null) {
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
            } else if (outlier > maxRegular.doubleValue()) {
                double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
                outliers.add(new Outlier(xx + state.getBarWidth() / 2.0, yyOutlier, oRadius));
            } else if (outlier < minRegular.doubleValue()) {
                double yyOutlier = rangeAxis.valueToJava2D(outlier, dataArea, location);
                outliers.add(new Outlier(xx + state.getBarWidth() / 2.0, yyOutlier, oRadius));
            }
            Collections.sort(outliers);
        }

        for (Outlier outlier : outliers) {
            outlierListCollection.add(outlier);
        }
    }

    return outlierListCollection;
}

private void drawOutliers(Graphics2D g2, OutlierListCollection outlierListCollection, double barWidth, double oRadius) {
    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, barWidth, oRadius, g2);
        } else {
            drawEllipse(point, oRadius, g2);
        }
    }
}

private void drawHighFarOut(double aRadius, Graphics2D g2, double xx, double maxAxisValue) {
    double side = aRadius * 2;
    g2.draw(new Line2D.Double(xx - side, maxAxisValue, xx + side, maxAxisValue));
    g2.draw(new Line2D.Double(xx - side, maxAxisValue + side, xx + side, maxAxisValue + side));
    g2.draw(new Line2D.Double(xx, maxAxisValue + side, xx, maxAxisValue));
}

private void drawLowFarOut(double aRadius, Graphics2D g2, double xx, double minAxisValue) {
    double side = aRadius * 2;
    g2.draw(new Line2D.Double(xx - side, minAxisValue, xx + side, minAxisValue));
    g2.draw(new Line2D.Double(xx - side, minAxisValue - side, xx + side, minAxisValue - side));
    g2.draw(new Line2D.Double(xx, minAxisValue - side, xx, minAxisValue));
}