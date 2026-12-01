protected void drawHorizontalItem(Graphics2D g2,
                                      CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      ValueAxis rangeAxis,
                                      CategoryDataset dataset,
                                      int row,
                                      int column) {

        Number dataValue = dataset.getValue(row, column);
        if (dataValue == null) {
            return;
        }

        double value = adjustValueBasedOnClip(dataValue.doubleValue());
        if (value == 0.0) {
            return;
        }

        double base = getBaseValue();
        RectangleEdge edge = plot.getRangeAxisEdge();
        double[] barDimensions = calculateBarDimensions(base, value, dataArea, edge, domainAxis, column, state);
        Rectangle2D bar = createBar(barDimensions, row, state);

        Paint itemPaint = getItemPaint(row, column);
        GradientPaintTransformer t = getGradientPaintTransformer();
        if (t != null && itemPaint instanceof GradientPaint) {
            itemPaint = t.transform((GradientPaint) itemPaint, bar);
        }
        g2.setPaint(itemPaint);
        g2.fill(bar);

        if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
            drawBarOutline(g2, bar, row, column);
        }

        CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
        if (generator != null && isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, generator, bar, (barDimensions[0] > barDimensions[1]));
        }

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }

    private double adjustValueBasedOnClip(double value) {
        double lclip = getLowerClip();
        double uclip = getUpperClip();

        if (uclip <= 0.0) {
            if (value >= uclip) {
                return 0.0;
            }
            if (value <= lclip) {
                value = lclip;
            }
        } else if (lclip <= 0.0) {
            if (value >= uclip) {
                value = uclip;
            } else if (value <= lclip) {
                value = lclip;
            }
        } else {
            if (value <= lclip) {
                return 0.0;
            }
            if (value >= uclip) {
                value = uclip;
            }
        }

        return value;
    }

    private double getBaseValue() {
        double lclip = getLowerClip();
        double uclip = getUpperClip();

        if (uclip <= 0.0) {
            return uclip;
        } else if (lclip <= 0.0) {
            return 0.0;
        } else {
            return lclip;
        }
    }

    private double[] calculateBarDimensions(double base, double value, Rectangle2D dataArea, RectangleEdge edge, CategoryAxis domainAxis, int column, CategoryItemRendererState state) {
        double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
        double rectX = Math.min(transX1, transX2);
        double rectWidth = Math.abs(transX2 - transX1);
        double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

        return new double[]{transX1, transX2, rectX, rectWidth, rectY};
    }

    private Rectangle2D createBar(double[] barDimensions, int row, CategoryItemRendererState state) {
        double rectHeight = 0.0;
        double widthFactor = 1.0;
        double seriesBarWidth = getSeriesBarWidth(row);
        if (!Double.isNaN(seriesBarWidth)) {
            widthFactor = seriesBarWidth;
        }
        rectHeight = widthFactor * state.getBarWidth();
        double rectY = barDimensions[4] + (1 - widthFactor) * state.getBarWidth() / 2.0;
        int seriesCount = getRowCount();
        double shift = 0.0;
        if (seriesCount > 1) {
            shift = rectHeight * 0.20 / (seriesCount - 1);
        }

        return new Rectangle2D.Double(barDimensions[2], (rectY + ((seriesCount - 1 - row) * shift)), barDimensions[3], (rectHeight - (seriesCount - 1 - row) * shift * 2));
    }

    private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }