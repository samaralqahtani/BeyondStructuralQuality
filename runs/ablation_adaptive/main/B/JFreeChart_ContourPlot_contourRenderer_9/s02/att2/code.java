public void contourRenderer(Graphics2D g2,
                                Rectangle2D dataArea,
                                PlotRenderingInfo info,
                                ContourPlot plot,
                                ValueAxis horizontalAxis,
                                ValueAxis verticalAxis,
                                ColorBar colorBar,
                                ContourDataset data,
                                CrosshairState crosshairState) {

        EntityCollection entities = getEntityCollection(info);
        Rectangle2D.Double rect = new Rectangle2D.Double();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Number[] xNumber = data.getXValues();
        Number[] yNumber = data.getYValues();
        Number[] zNumber = data.getZValues();

        double[] x = getDoubleValues(xNumber);
        double[] y = getDoubleValues(yNumber);

        int[] xIndex = data.indexX();
        int[] indexX = data.getXIndices();
        boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
        boolean horizInverted = isHorizInverted(horizontalAxis);

        double transX, transXm1, transXp1, transDXm1, transDXp1, transDX;
        double transY, transYm1, transYp1, transDYm1, transDYp1, transDY;
        int iMax = xIndex[xIndex.length - 1];

        for (int k = 0; k < x.length; k++) {
            int i = xIndex[k];
            if (indexX[i] == k) { 
                transX = calculateTransX(i, iMax, x, k, indexX, dataArea, horizontalAxis, horizInverted);
                transDX = transDXm1 + transDXp1;

                transY = calculateTransY(i, iMax, y, k, indexX, dataArea, verticalAxis, vertInverted);
                transDY = transDYm1 + transDYp1;

                rect.setRect(transX, transY, transDX, transDY);
                fillRectangle(g2, colorBar, zNumber, k, rect);
            }

            entities = addEntity(entities, data, k, rect);
            updateCrosshairState(crosshairState, plot, x, y, k, transX, transY);
        }

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private EntityCollection getEntityCollection(PlotRenderingInfo info) {
        return info != null ? info.getOwner().getEntityCollection() : null;
    }

    private double[] getDoubleValues(Number[] numberValues) {
        double[] doubleValues = new double[numberValues.length];
        for (int i = 0; i < doubleValues.length; i++) {
            doubleValues[i] = numberValues[i].doubleValue();
        }
        return doubleValues;
    }

    private boolean isHorizInverted(ValueAxis horizontalAxis) {
        return horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();
    }

    private double calculateTransX(int i, int iMax, double[] x, int k, int[] indexX, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
        double transX, transXm1, transXp1, transDXm1, transDXp1;
        if (i == 0) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXm1 = transX;
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        } else if (i == iMax) {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXm1 = horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM);
            transXp1 = transX;
            transDXm1 = Math.abs(0.5 * (transX - transXm1));
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        } else {
            transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
            transXp1 = horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM);
            transDXm1 = transDXp1;
            transDXp1 = Math.abs(0.5 * (transX - transXp1));
        }

        if (horizInverted) {
            transX -= transDXp1;
        } else {
            transX -= transDXm1;
        }
        return transX;
    }

    private double calculateTransY(int i, int iMax, double[] y, int k, int[] indexX, Rectangle2D dataArea, ValueAxis verticalAxis, boolean vertInverted) {
        double transY, transYm1, transYp1, transDYm1, transDYp1;
        if (i == 0) {
            transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
            transYm1 = transY;
            transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
            transDYm1 = Math.abs(0.5 * (transY - transYm1));
            transDYp1 = Math.abs(0.5 * (transY - transYp1));
        } else if (i == iMax) {
            transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
            transYm1 = verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT);
            transYp1 = transY;
            transDYm1 = Math.abs(0.5 * (transY - transYm1));
            transDYp1 = Math.abs(0.5 * (transY - transYp1));
        } else {
            transY = verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
            transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
            transDYm1 = transDYp1;
            transDYp1 = Math.abs(0.5 * (transY - transYp1));
        }

        if (vertInverted) {
            transY -= transDYm1;
        } else {
            transY -= transDYp1;
        }
        return transY;
    }

    private void fillRectangle(Graphics2D g2, ColorBar colorBar, Number[] zNumber, int k, Rectangle2D.Double rect) {
        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
            g2.fill(rect);
        } else if (this.missingPaint != null) {
            g2.setPaint(this.missingPaint);
            g2.fill(rect);
        }
    }

    private EntityCollection addEntity(EntityCollection entities, ContourDataset data, int k, Rectangle2D.Double rect) {
        if (entities != null) {
            String tip = "";
            if (getToolTipGenerator() != null) {
                tip = this.toolTipGenerator.generateToolTip(data, k);
            }
            String url = null;
            ContourEntity entity = new ContourEntity((Rectangle2D.Double) rect.clone(), tip, url);
            entity.setIndex(k);
            entities.add(entity);
        }
        return entities;
    }

    private void updateCrosshairState(CrosshairState crosshairState, ContourPlot plot, double[] x, double[] y, int k, double transX, double transY) {
        if (plot.isDomainCrosshairLockedOnData()) {
            if (plot.isRangeCrosshairLockedOnData()) {
                crosshairState.updateCrosshairPoint(x[k], y[k], transX, transY, PlotOrientation.VERTICAL);
            } else {
                crosshairState.updateCrosshairX(transX);
            }
        } else {
            if (plot.isRangeCrosshairLockedOnData()) {
                crosshairState.updateCrosshairY(transY);
            }
        }
    }