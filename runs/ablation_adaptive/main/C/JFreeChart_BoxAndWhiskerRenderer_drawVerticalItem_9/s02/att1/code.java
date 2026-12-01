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

    double categoryStart = calculateCategoryStart(domainAxis, dataArea, plot, column);
    double xx = adjustBoxPosition(categoryStart, state, dataArea, row);

    g2.setPaint(getItemPaint(row, column));
    g2.setStroke(getItemStroke(row, column));

    double aRadius = 0;                 // average radius
    RectangleEdge location = plot.getRangeAxisEdge();

    Shape box = drawBoxAndWhisker(bawDataset, g2, xx, state, dataArea, rangeAxis, row, column, location);

    g2.setPaint(this.artifactPaint);

    if (this.meanVisible) {
        drawMeanMarker(bawDataset, g2, xx, state, dataArea, rangeAxis, row, column, location, aRadius);
    }

    if (this.medianVisible) {
        drawMedianLine(bawDataset, g2, xx, state, dataArea, rangeAxis, row, column, location);
    }

    g2.setPaint(getItemPaint(row, column));

    OutlierListCollection outlierListCollection = createOutlierListCollection(bawDataset, g2, xx, state, dataArea, rangeAxis, row, column, location);

    drawOutliers(g2, state, outlierListCollection);

    if (state.getInfo() != null && box != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, box);
        }
    }
}

private double calculateCategoryStart(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column) {
    return domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double adjustBoxPosition(double categoryStart, CategoryItemRendererState state, Rectangle2D dataArea, int row) {
    double categoryWidth = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - categoryStart;
    double xx = categoryStart;
    int seriesCount = getRowCount();
    int categoryCount = getColumnCount();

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

private Shape drawBoxAndWhisker(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, double xx, CategoryItemRendererState state, Rectangle2D dataArea, ValueAxis rangeAxis, int row, int column, RectangleEdge location) {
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

        drawUpperShadow(g2, xxmid, yyMax, yyQ3, xx, state);
        drawLowerShadow(g2, xxmid, yyMin, yyQ1, xx, state);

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

private void drawUpperShadow(Graphics2D g2, double xxmid, double yyMax, double yyQ3, double xx, CategoryItemRendererState state) {
    g2.draw(new Line2D.Double(xxmid, yyMax, xxmid, yyQ3));
    g2.draw(new Line2D.Double(xx, yyMax, xx + state.getBarWidth(), yyMax));
}

private void drawLowerShadow(Graphics2D g2, double xxmid, double yyMin, double yyQ1, double xx, CategoryItemRendererState state) {
    g2.draw(new Line2D.Double(xxmid, yyMin, xxmid, yyQ1));
    g2.draw(new Line2D.Double(xx, yyMin, xx + state.getBarWidth(), yyMin));
}

private void drawMeanMarker(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, double xx, CategoryItemRendererState state, Rectangle2D dataArea, ValueAxis rangeAxis, int row, int column, RectangleEdge location, double aRadius) {
    Number yMean = bawDataset.getMeanValue(row, column);
    if (yMean != null) {
        double yyAverage = rangeAxis.valueToJava2D(yMean.doubleValue(), dataArea, location);
        aRadius = state.getBarWidth() / 4;
        if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
            Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx + aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
            g2.fill(avgEllipse);
            g2.draw(avgEllipse);
        }
    }
}

private void drawMedianLine(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, double xx, CategoryItemRendererState state, Rectangle2D dataArea, ValueAxis rangeAxis, int row, int column, RectangleEdge location) {
    Number yMedian = bawDataset.getMedianValue(row, column);
    if (yMedian != null) {
        double yyMedian = rangeAxis.valueToJava2D(yMedian.doubleValue(), dataArea, location);
        g2.draw(new Line2D.Double(xx, yyMedian, xx + state.getBarWidth(), yyMedian));
    }
}

private OutlierListCollection createOutlierListCollection(BoxAndWhiskerCategoryDataset bawDataset, Graphics2D g2, double xx, CategoryItemRendererState state, Rectangle2D dataArea, ValueAxis rangeAxis, int row, int column, RectangleEdge location) {
    double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, location) + state.getBarWidth() / 4;
    double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, location) - state.getBarWidth() / 4;

    double oRadius = state.getBarWidth() / 3;    // outlier radius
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

private void drawOutliers(Graphics2D g2, CategoryItemRendererState state, OutlierListCollection outlierListCollection) {
    for (OutlierList list : outlierListCollection) {
        Outlier outlier = list.getAveragedOutlier();
        Point2D point = outlier.getPoint();

        if (list.isMultiple()) {
            drawMultipleEllipse(point, state.getBarWidth(), outlier.getRadius(), g2);
        } else {
            drawEllipse(point, outlier.getRadius(), g2);
        }
    }

    if (outlierListCollection.isHighFarOut()) {
        drawHighFarOut(state.getBarWidth() / 4, g2, outlierListCollection.getHighFarOutPoint(), outlierListCollection.getMaxAxisValue());
    }

    if (outlierListCollection.isLowFarOut()) {
        drawLowFarOut(state.getBarWidth() / 4, g2, outlierListCollection.getLowFarOutPoint(), outlierListCollection.getMinAxisValue());
    }
}