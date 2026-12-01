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

        double value = adjustValueAccordingToClip(dataValue.doubleValue());
        if (value == -1) {
            return;
        }

        RectangleEdge edge = plot.getRangeAxisEdge();
        double[] transX = calculateTransX(rangeAxis, value, dataArea, edge);
        double rectX = Math.min(transX[0], transX[1]);
        double rectWidth = Math.abs(transX[1] - transX[0]);

        double rectY = calculateRectY(domainAxis, column, dataArea, plot, state);
        double rectHeight = calculateRectHeight(state, row);

        Rectangle2D bar = drawBar(g2, rectX, rectY, rectWidth, rectHeight, row, column);

        if (isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, getItemLabelGenerator(row, column), bar,
                    (transX[0] > transX[1]));
        }

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }

    private double adjustValueAccordingToClip(double value) {
        double base = 0.0;
        double lclip = getLowerClip();
        double uclip = getUpperClip();
        if (uclip <= 0.0) {
            if (value >= uclip) {
                return -1;
            }
            base = uclip;
            if (value <= lclip) {
                value = lclip;
            }
        } else if (lclip <= 0.0) {
            if (value >= uclip) {
                value = uclip;
            } else {
                if (value <= lclip) {
                    value = lclip;
                }
            }
        } else {
            if (value <= lclip) {
                return -1;
            }
            base = lclip;
            if (value >= uclip) {
                value = uclip;
            }
        }
        return value;
    }

    private double[] calculateTransX(ValueAxis rangeAxis, double value, Rectangle2D dataArea, RectangleEdge edge) {
        double base = 0.0;
        double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
        return new double[]{transX1, transX2};
    }

    private double calculateRectY(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state) {
        return domainAxis.getCategoryMiddle(column, getColumnCount(),
                dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
    }

    private double calculateRectHeight(CategoryItemRendererState state, int row) {
        double shift = 0.0;
        double rectHeight = 0.0;
        double widthFactor = 1.0;
        double seriesBarWidth = getSeriesBarWidth(row);
        if (!Double.isNaN(seriesBarWidth)) {
            widthFactor = seriesBarWidth;
        }
        rectHeight = widthFactor * state.getBarWidth();
        if (getRowCount() > 1) {
            shift = rectHeight * 0.20 / (getRowCount() - 1);
        }
        return rectHeight - (getRowCount() - 1 - row) * shift * 2;
    }

    private Rectangle2D drawBar(Graphics2D g2, double rectX, double rectY, double rectWidth, double rectHeight, int row, int column) {
        Rectangle2D bar = new Rectangle2D.Double(rectX,
                (rectY + ((getRowCount() - 1 - row) * rectHeight)), rectWidth,
                rectHeight);

        Paint itemPaint = getItemPaint(row, column);
        GradientPaintTransformer t = getGradientPaintTransformer();
        if (t != null && itemPaint instanceof GradientPaint) {
            itemPaint = t.transform((GradientPaint) itemPaint, bar);
        }
        g2.setPaint(itemPaint);
        g2.fill(bar);

        if (isDrawBarOutline()
                && rectHeight > BAR_OUTLINE_WIDTH_THRESHOLD) {
            Stroke stroke = getItemOutlineStroke(row, column);
            Paint paint = getItemOutlinePaint(row, column);
            if (stroke != null && paint != null) {
                g2.setStroke(stroke);
                g2.setPaint(paint);
                g2.draw(bar);
            }
        }
        return bar;
    }