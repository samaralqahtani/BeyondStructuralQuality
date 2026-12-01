public void contourRenderer(Graphics2D g2,
                                Rectangle2D dataArea,
                                PlotRenderingInfo info,
                                ContourPlot plot,
                                ValueAxis horizontalAxis,
                                ValueAxis verticalAxis,
                                ColorBar colorBar,
                                ContourDataset data,
                                CrosshairState crosshairState) {

        EntityCollection entities = getEntities(info);
        Rectangle2D.Double rect = new Rectangle2D.Double();

        setAntiAliasing(g2, RenderingHints.VALUE_ANTIALIAS_OFF);

        double[] x = getXValues(data);
        double[] y = getYValues(data);

        int[] xIndex = data.indexX();
        int[] indexX = data.getXIndices();
        boolean vertInverted = ((NumberAxis) verticalAxis).isInverted();
        boolean horizInverted = isHorizInverted(horizontalAxis);

        double transX, transXm1, transXp1, transDXm1, transDXp1, transDX;
        double transY, transYm1, transYp1, transDYm1, transDYp1, transDY;
        int iMax = xIndex[xIndex.length - 1];

        for (int k = 0; k < x.length; k++) {
            int i = xIndex[k];
            if (indexX[i] == k) { // this is a new column
                transX = getTransX(i, iMax, x, k, dataArea, horizontalAxis, horizInverted);
                transDX = getTransDX(i, iMax, x, k, dataArea, horizontalAxis, horizInverted);

                transY = getTransY(k, y, dataArea, verticalAxis);
                transYm1 = transY;
                if (k + 1 == y.length) {
                    continue;
                }
                transYp1 = verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT);
                transDYm1 = Math.abs(0.5 * (transY - transYm1));
                transDYp1 = Math.abs(0.5 * (transY - transYp1));
            } else {
                transY = getTransYEndOfColumn(i, indexX, x.length, k, y, dataArea, verticalAxis);
                transDYm1 = getTransDYEndOfColumn(i, indexX, x.length, k, y, dataArea, verticalAxis);
            }

            transY = adjustTransY(transY, transDYm1, vertInverted);
            transDY = transDYm1 + transDYp1;

            rect.setRect(transX, transY, transDX, transDY);
            fillRectangle(g2, colorBar, rect, data, k);

            entities = addEntity(entities, rect, data, k);
            updateCrosshairState(crosshairState, plot, x, y, transX, transY, k);
        }

        setAntiAliasing(g2, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private EntityCollection getEntities(PlotRenderingInfo info) {
        if (info != null) {
            return info.getOwner().getEntityCollection();
        }
        return null;
    }

    private void setAntiAliasing(Graphics2D g2, Object value) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, value);
    }

    private double[] getXValues(ContourDataset data) {
        Number[] xNumber = data.getXValues();
        double[] x = new double[xNumber.length];
        for (int i = 0; i < x.length; i++) {
            x[i] = xNumber[i].doubleValue();
        }
        return x;
    }

    private double[] getYValues(ContourDataset data) {
        Number[] yNumber = data.getYValues();
        double[] y = new double[yNumber.length];
        for (int i = 0; i < y.length; i++) {
            y[i] = yNumber[i].doubleValue();
        }
        return y;
    }

    private boolean isHorizInverted(ValueAxis horizontalAxis) {
        return horizontalAxis instanceof NumberAxis && ((NumberAxis) horizontalAxis).isInverted();
    }

    private double getTransX(int i, int iMax, double[] x, int k, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
        double transX = horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM);
        if (horizInverted) {
            transX -= getTransDX(i, iMax, x, k, dataArea, horizontalAxis, horizInverted);
        } else {
            transX -= getTransDX(i, iMax, x, k, dataArea, horizontalAxis, horizInverted);
        }
        return transX;
    }

    private double getTransDX(int i, int iMax, double[] x, int k, Rectangle2D dataArea, ValueAxis horizontalAxis, boolean horizInverted) {
        double transDXm1, transDXp1;
        if (i == 0) {
            transDXm1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM)));
            transDXp1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM)));
        } else if (i == iMax) {
            transDXm1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - horizontalAxis.valueToJava2D(x[indexX[i - 1]], dataArea, RectangleEdge.BOTTOM)));
            transDXp1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM)));
        } else {
            transDXm1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM)));
            transDXp1 = Math.abs(0.5 * (horizontalAxis.valueToJava2D(x[k], dataArea, RectangleEdge.BOTTOM) - horizontalAxis.valueToJava2D(x[indexX[i + 1]], dataArea, RectangleEdge.BOTTOM)));
        }
        return transDXm1 + transDXp1;
    }

    private double getTransY(int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis) {
        return verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
    }

    private double getTransYEndOfColumn(int i, int[] indexX, int length, int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis) {
        if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == length - 1) {
            return verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        } else {
            return verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT);
        }
    }

    private double getTransDYEndOfColumn(int i, int[] indexX, int length, int k, double[] y, Rectangle2D dataArea, ValueAxis verticalAxis) {
        if ((i < indexX.length - 1 && indexX[i + 1] - 1 == k) || k == length - 1) {
            return Math.abs(0.5 * (verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT) - verticalAxis.valueToJava2D(y[k - 1], dataArea, RectangleEdge.LEFT)));
        } else {
            return Math.abs(0.5 * (verticalAxis.valueToJava2D(y[k], dataArea, RectangleEdge.LEFT) - verticalAxis.valueToJava2D(y[k + 1], dataArea, RectangleEdge.LEFT)));
        }
    }

    private double adjustTransY(double transY, double transDYm1, boolean vertInverted) {
        if (vertInverted) {
            return transY - transDYm1;
        } else {
            return transY - transDYm1;
        }
    }

    private void fillRectangle(Graphics2D g2, ColorBar colorBar, Rectangle2D.Double rect, ContourDataset data, int k) {
        Number[] zNumber = data.getZValues();
        if (zNumber[k] != null) {
            g2.setPaint(colorBar.getPaint(zNumber[k].doubleValue()));
            g2.fill(rect);
        } else if (this.missingPaint != null) {
            g2.setPaint(this.missingPaint);
            g2.fill(rect);
        }
    }

    private EntityCollection addEntity(EntityCollection entities, Rectangle2D.Double rect, ContourDataset data, int k) {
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

    private void updateCrosshairState(CrosshairState crosshairState, ContourPlot plot, double[] x, double[] y, double transX, double transY, int k) {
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