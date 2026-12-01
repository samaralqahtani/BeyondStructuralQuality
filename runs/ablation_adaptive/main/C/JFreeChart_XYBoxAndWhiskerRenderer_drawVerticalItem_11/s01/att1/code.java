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
        drawOutliers(g2, boxAndWhiskerData, series, item, xx, width, yyValues, dataArea, rangeAxis, plot, entities);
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
        double yyMax = rangeAxis.valueToJava2D(data.getMaxRegularValue(series, item).doubleValue(), dataArea, location);
        double yyMin = rangeAxis.valueToJava2D(data.getMinRegularValue(series, item).doubleValue(), dataArea, location);
        double yyMedian = rangeAxis.valueToJava2D(data.getMedianValue(series, item).doubleValue(), dataArea, location);
        double yyAverage = data.getMeanValue(series, item) != null ? rangeAxis.valueToJava2D(data.getMeanValue(series, item).doubleValue(), dataArea, location) : 0.0;
        double yyQ1Median = rangeAxis.valueToJava2D(data.getQ1Value(series, item).doubleValue(), dataArea, location);
        double yyQ3Median = rangeAxis.valueToJava2D(data.getQ3Value(series, item).doubleValue(), dataArea, location);
        return new double[]{yyMax, yyMin, yyMedian, yyAverage, yyQ1Median, yyQ3Median};
    }

    private double calculateBoxWidth(BoxAndWhiskerXYDataset data, int series, Rectangle2D dataArea) {
        double exactBoxWidth = getBoxWidth();
        double width = exactBoxWidth;
        double dataAreaX = dataArea.getMaxX() - dataArea.getMinX();
        double maxBoxPercent = 0.1;
        double maxBoxWidth = dataAreaX * maxBoxPercent;
        if (exactBoxWidth <= 0.0) {
            int itemCount = data.getItemCount(series);
            exactBoxWidth = dataAreaX / itemCount * 4.5 / 7;
            width = Math.max(Math.min(exactBoxWidth, maxBoxWidth), 3);
        }
        return width;
    }

    private void drawBoxAndWhisker(Graphics2D g2, double xx, double[] yyValues, double width) {
        double yyMax = yyValues[0];
        double yyMin = yyValues[1];
        double yyMedian = yyValues[2];
        double yyAverage = yyValues[3];
        double yyQ1Median = yyValues[4];
        double yyQ3Median = yyValues[5];

        // draw the upper shadow
        g2.draw(new Line2D.Double(xx, yyMax, xx, yyQ3Median));
        g2.draw(new Line2D.Double(xx - width / 2, yyMax, xx + width / 2, yyMax));

        // draw the lower shadow
        g2.draw(new Line2D.Double(xx, yyMin, xx, yyQ1Median));
        g2.draw(new Line2D.Double(xx - width / 2, yyMin, xx + width / 2, yyMin));

        // draw the body
        Shape box = yyQ1Median > yyQ3Median ? new Rectangle2D.Double(xx - width / 2, yyQ3Median, width, yyQ1Median - yyQ3Median) : new Rectangle2D.Double(xx - width / 2, yyQ1Median, width, yyQ3Median - yyQ1Median);
        if (this.fillBox) {
            g2.setPaint(lookupBoxPaint(series, item));
            g2.fill(box);
        }
        g2.setStroke(getItemOutlineStroke(series, item));
        g2.setPaint(getItemOutlinePaint(series, item));
        g2.draw(box);

        // draw median
        g2.setPaint(getArtifactPaint());
        g2.draw(new Line2D.Double(xx - width / 2, yyMedian, xx + width / 2, yyMedian));

        // draw average - SPECIAL AIMS REQUIREMENT
        if (yyAverage != 0.0) {
            double aRadius = width / 4;
            // here we check that the average marker will in fact be visible before drawing it...
            if ((yyAverage > (dataArea.getMinY() - aRadius)) && (yyAverage < (dataArea.getMaxY() + aRadius))) {
                Ellipse2D.Double avgEllipse = new Ellipse2D.Double(xx - aRadius, yyAverage - aRadius, aRadius * 2, aRadius * 2);
                g2.fill(avgEllipse);
                g2.draw(avgEllipse);
            }
        }
    }

    private void drawOutliers(Graphics2D g2, BoxAndWhiskerXYDataset data, int series, int item, double xx, double width, double[] yyValues, Rectangle2D dataArea, ValueAxis rangeAxis, XYPlot plot, EntityCollection entities) {
        double yyAverage = yyValues[3];
        double oRadius = width / 3;    // outlier radius

        List outliers = new ArrayList();
        OutlierListCollection outlierListCollection = new OutlierListCollection();

        /* From outlier array sort out which are outliers and put these into an arraylist. If there are any farouts, set the flag on the OutlierListCollection */
        for (int i = 0; i < data.getOutliers(series, item).size(); i++) {
            double outlier = ((Number) data.getOutliers(series, item).get(i)).doubleValue();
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

        // Process outliers. Each outlier is either added to the appropriate outlier list or a new outlier list is made
        for (Iterator iterator = outliers.iterator(); iterator.hasNext();) {
            Outlier outlier = (Outlier) iterator.next();
            outlierListCollection.add(outlier);
        }

        // draw yOutliers
        double maxAxisValue = rangeAxis.valueToJava2D(rangeAxis.getUpperBound(), dataArea, plot.getRangeAxisEdge()) + aRadius;
        double minAxisValue = rangeAxis.valueToJava2D(rangeAxis.getLowerBound(), dataArea, plot.getRangeAxisEdge()) - aRadius;

        // draw outliers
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

        // draw farout
        if (outlierListCollection.isHighFarOut()) {
            drawHighFarOut(aRadius, g2, xx, maxAxisValue);
        }

        if (outlierListCollection.isLowFarOut()) {
            drawLowFarOut(aRadius, g2, xx, minAxisValue);
        }

        // add an entity for the item...
        if (entities != null && box.intersects(dataArea)) {
            addEntity(entities, box, dataset, series, item, xx, yyAverage);
        }
    }