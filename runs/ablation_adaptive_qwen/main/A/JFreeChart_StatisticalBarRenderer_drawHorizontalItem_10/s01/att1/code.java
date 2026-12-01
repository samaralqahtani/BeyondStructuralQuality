protected void drawHorizontalItem(Graphics2D g2,
                                      CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      ValueAxis rangeAxis,
                                      StatisticalCategoryDataset dataset,
                                      int visibleRow,
                                      int row,
                                      int column) {

        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        double rectY = calculateRectY(domainAxis, column, dataArea, xAxisLocation, state, visibleRow);
        
        Number meanValue = dataset.getMeanValue(row, column);
        if (meanValue == null) {
            return;
        }
        
        ValueBounds bounds = calculateValueBounds(meanValue.doubleValue());
        if (bounds.shouldSkip()) {
            return;
        }
        
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        Rectangle2D bar = createBarRectangle(rangeAxis, dataArea, yAxisLocation, bounds, rectY, state);
        
        drawBar(g2, bar, row, column);
        drawBarOutline(g2, state, bar, row, column);
        drawErrorIndicators(g2, rangeAxis, dataArea, yAxisLocation, dataset, row, column, 
                          meanValue.doubleValue(), rectY, state.getBarWidth());
        drawItemLabels(g2, dataset, row, column, plot, bar, bounds.value < 0.0);
        addEntityIfRequired(state, dataset, row, column, bar);
    }

    private double calculateRectY(CategoryAxis domainAxis, int column, Rectangle2D dataArea, 
                                 RectangleEdge xAxisLocation, CategoryItemRendererState state, int visibleRow) {
        double rectY = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
        
        int seriesCount = state.getVisibleSeriesCount() >= 0 ? state.getVisibleSeriesCount() : getRowCount();
        int categoryCount = getColumnCount();
        
        if (seriesCount > 1) {
            double seriesGap = dataArea.getHeight() * getItemMargin() / (categoryCount * (seriesCount - 1));
            rectY = rectY + visibleRow * (state.getBarWidth() + seriesGap);
        } else {
            rectY = rectY + visibleRow * state.getBarWidth();
        }
        return rectY;
    }

    private ValueBounds calculateValueBounds(double value) {
        double base = 0.0;
        double lclip = getLowerClip();
        double uclip = getUpperClip();

        if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
            if (value >= uclip) {
                return ValueBounds.SKIP; // bar is not visible
            }
            base = uclip;
            if (value <= lclip) {
                value = lclip;
            }
        }
        else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
            if (value >= uclip) {
                value = uclip;
            }
            else {
                if (value <= lclip) {
                    value = lclip;
                }
            }
        }
        else { // cases 9, 10, 11 and 12
            if (value <= lclip) {
                return ValueBounds.SKIP; // bar is not visible
            }
            base = getLowerClip();
            if (value >= uclip) {
               value = uclip;
            }
        }
        
        return new ValueBounds(base, value, false);
    }

    private Rectangle2D createBarRectangle(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                          RectangleEdge yAxisLocation, ValueBounds bounds, 
                                          double rectY, CategoryItemRendererState state) {
        double transY1 = rangeAxis.valueToJava2D(bounds.base, dataArea, yAxisLocation);
        double transY2 = rangeAxis.valueToJava2D(bounds.value, dataArea, yAxisLocation);
        double rectX = Math.min(transY2, transY1);
        double rectHeight = state.getBarWidth();
        double rectWidth = Math.abs(transY2 - transY1);
        
        return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    }

    private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
        Paint itemPaint = getItemPaint(row, column);
        GradientPaintTransformer t = getGradientPaintTransformer();
        if (t != null && itemPaint instanceof GradientPaint) {
            itemPaint = t.transform((GradientPaint) itemPaint, bar);
        }
        g2.setPaint(itemPaint);
        g2.fill(bar);
    }

    private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, Rectangle2D bar, 
                               int row, int column) {
        if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
            Stroke stroke = getItemOutlineStroke(row, column);
            Paint paint = getItemOutlinePaint(row, column);
            if (stroke != null && paint != null) {
                g2.setStroke(stroke);
                g2.setPaint(paint);
                g2.draw(bar);
            }
        }
    }

    private void drawErrorIndicators(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, 
                                    RectangleEdge yAxisLocation, StatisticalCategoryDataset dataset, 
                                    int row, int column, double meanValue, double rectY, double rectHeight) {
        Number n = dataset.getStdDevValue(row, column);
        if (n != null) {
            double valueDelta = n.doubleValue();
            double highVal = rangeAxis.valueToJava2D(meanValue + valueDelta, dataArea, yAxisLocation);
            double lowVal = rangeAxis.valueToJava2D(meanValue - valueDelta, dataArea, yAxisLocation);

            setIndicatorPaintAndStroke(g2, row, column);
            
            Line2D line = new Line2D.Double(lowVal, rectY + rectHeight / 2.0d,
                                           highVal, rectY + rectHeight / 2.0d);
            g2.draw(line);
            line = new Line2D.Double(highVal, rectY + rectHeight * 0.25,
                                     highVal, rectY + rectHeight * 0.75);
            g2.draw(line);
            line = new Line2D.Double(lowVal, rectY + rectHeight * 0.25,
                                     lowVal, rectY + rectHeight * 0.75);
            g2.draw(line);
        }
    }

    private void setIndicatorPaintAndStroke(Graphics2D g2, int row, int column) {
        if (this.errorIndicatorPaint != null) {
            g2.setPaint(this.errorIndicatorPaint);
        } else {
            g2.setPaint(getItemOutlinePaint(row, column));
        }
        if (this.errorIndicatorStroke != null) {
            g2.setStroke(this.errorIndicatorStroke);
        } else {
            g2.setStroke(getItemOutlineStroke(row, column));
        }
    }

    private void drawItemLabels(Graphics2D g2, StatisticalCategoryDataset dataset, int row, int column, 
                               CategoryPlot plot, Rectangle2D bar, boolean isNegativeValue) {
        CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
        if (generator != null && isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, generator, bar, isNegativeValue);
        }
    }

    private void addEntityIfRequired(CategoryItemRendererState state, StatisticalCategoryDataset dataset, 
                                    int row, int column, Rectangle2D bar) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }

    private static class ValueBounds {
        static final ValueBounds SKIP = new ValueBounds(0, 0, true);
        
        final double base;
        final double value;
        final boolean skip;
        
        ValueBounds(double base, double value, boolean skip) {
            this.base = base;
            this.value = value;
            this.skip = skip;
        }
        
        boolean shouldSkip() {
            return skip;
        }
    }