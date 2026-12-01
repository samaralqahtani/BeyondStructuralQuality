public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
            PlotState parentState, PlotRenderingInfo state) {

        if (!isDrawable(area)) {
            return;
        }

        state = initialiseState(state, area);
        Rectangle2D dataArea = calculateDataArea(g2, area);

        if (getRenderer() != null) {
            getRenderer().drawBackground(g2, this, dataArea);
        } else {
            drawBackground(g2, dataArea);
        }

        Map axisStateMap = drawAxes(g2, area, dataArea, state);
        anchor = adjustAnchor(anchor, dataArea);
        CategoryCrosshairState crosshairState = initialiseCrosshairState(anchor);

        Shape savedClip = g2.getClip();
        g2.clip(dataArea);

        drawGridlines(g2, dataArea, axisStateMap);
        drawMarkers(g2, dataArea);
        boolean foundData = renderDataItems(g2, dataArea, state, crosshairState);

        drawAnnotations(g2, dataArea);
        g2.setClip(savedClip);

        if (!foundData) {
            drawNoDataMessage(g2, dataArea);
        }

        updateCrosshairValues(crosshairState);
        drawCrosshairs(g2, dataArea, crosshairState);

        if (isOutlineVisible()) {
            drawOutline(g2, dataArea);
        }
    }

    private boolean isDrawable(Rectangle2D area) {
        return area.getWidth() > MINIMUM_WIDTH_TO_DRAW && area.getHeight() > MINIMUM_HEIGHT_TO_DRAW;
    }

    private PlotRenderingInfo initialiseState(PlotRenderingInfo state, Rectangle2D area) {
        if (state == null) {
            state = new PlotRenderingInfo(null);
        }
        state.setPlotArea(area);
        return state;
    }

    private Rectangle2D calculateDataArea(Graphics2D g2, Rectangle2D area) {
        RectangleInsets insets = getInsets();
        insets.trim(area);
        AxisSpace space = calculateAxisSpace(g2, area);
        Rectangle2D dataArea = space.shrink(area, null);
        this.axisOffset.trim(dataArea);
        return dataArea;
    }

    private Point2D adjustAnchor(Point2D anchor, Rectangle2D dataArea) {
        if (anchor != null && !dataArea.contains(anchor)) {
            anchor = ShapeUtilities.getPointInRectangle(anchor.getX(), anchor.getY(), dataArea);
        }
        return anchor;
    }

    private CategoryCrosshairState initialiseCrosshairState(Point2D anchor) {
        CategoryCrosshairState crosshairState = new CategoryCrosshairState();
        crosshairState.setCrosshairDistance(Double.POSITIVE_INFINITY);
        crosshairState.setAnchor(anchor);
        crosshairState.setAnchorX(Double.NaN);
        crosshairState.setAnchorY(Double.NaN);
        if (anchor != null) {
            ValueAxis rangeAxis = getRangeAxis();
            if (rangeAxis != null) {
                double y = calculateCrosshairY(rangeAxis, anchor);
                crosshairState.setAnchorY(y);
            }
        }
        crosshairState.setRowKey(getDomainCrosshairRowKey());
        crosshairState.setColumnKey(getDomainCrosshairColumnKey());
        crosshairState.setCrosshairY(getRangeCrosshairValue());
        return crosshairState;
    }

    private double calculateCrosshairY(ValueAxis rangeAxis, Point2D anchor) {
        double y;
        if (getOrientation() == PlotOrientation.VERTICAL) {
            y = rangeAxis.java2DToValue(anchor.getY(), dataArea, getRangeAxisEdge());
        } else {
            y = rangeAxis.java2DToValue(anchor.getX(), dataArea, getRangeAxisEdge());
        }
        return y;
    }

    private void drawGridlines(Graphics2D g2, Rectangle2D dataArea, Map axisStateMap) {
        drawDomainGridlines(g2, dataArea);
        AxisState rangeAxisState = getRangeAxisState(axisStateMap);
        if (rangeAxisState != null) {
            drawRangeGridlines(g2, dataArea, rangeAxisState.getTicks());
            drawZeroRangeBaseline(g2, dataArea);
        }
    }

    private AxisState getRangeAxisState(Map axisStateMap) {
        AxisState rangeAxisState = (AxisState) axisStateMap.get(getRangeAxis());
        if (rangeAxisState == null && parentState != null) {
            rangeAxisState = (AxisState) parentState.getSharedAxisStates().get(getRangeAxis());
        }
        return rangeAxisState;
    }

    private void drawMarkers(Graphics2D g2, Rectangle2D dataArea) {
        for (int i = 0; i < this.renderers.size(); i++) {
            drawDomainMarkers(g2, dataArea, i, Layer.BACKGROUND);
            drawRangeMarkers(g2, dataArea, i, Layer.BACKGROUND);
        }
    }

    private boolean renderDataItems(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
        boolean foundData = false;
        Composite originalComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, getForegroundAlpha()));
        DatasetRenderingOrder order = getDatasetRenderingOrder();
        if (order == DatasetRenderingOrder.FORWARD) {
            foundData = renderInOrder(g2, dataArea, state, crosshairState);
        } else {
            foundData = renderInReverseOrder(g2, dataArea, state, crosshairState);
        }
        g2.setComposite(originalComposite);
        return foundData;
    }

    private boolean renderInOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
        boolean foundData = false;
        for (int i = 0; i < this.datasets.size(); i++) {
            foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
        }
        return foundData;
    }

    private boolean renderInReverseOrder(Graphics2D g2, Rectangle2D dataArea, PlotRenderingInfo state, CategoryCrosshairState crosshairState) {
        boolean foundData = false;
        for (int i = this.datasets.size() - 1; i >= 0; i--) {
            foundData = render(g2, dataArea, i, state, crosshairState) || foundData;
        }
        return foundData;
    }

    private void updateCrosshairValues(CategoryCrosshairState crosshairState) {
        int datasetIndex = crosshairState.getDatasetIndex();
        setCrosshairDatasetIndex(datasetIndex, false);
        Comparable rowKey = crosshairState.getRowKey();
        Comparable columnKey = crosshairState.getColumnKey();
        setDomainCrosshairRowKey(rowKey, false);
        setDomainCrosshairColumnKey(columnKey, false);
    }

    private void drawCrosshairs(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState) {
        drawDomainCrosshair(g2, dataArea, crosshairState);
        drawRangeCrosshair(g2, dataArea, crosshairState);
    }

    private void drawDomainCrosshair(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState) {
        if (isDomainCrosshairVisible() && crosshairState.getColumnKey() != null) {
            Paint paint = getDomainCrosshairPaint();
            Stroke stroke = getDomainCrosshairStroke();
            drawDomainCrosshair(g2, dataArea, this.orientation,
                    crosshairState.getDatasetIndex(), crosshairState.getRowKey(), crosshairState.getColumnKey(), stroke, paint);
        }
    }

    private void drawRangeCrosshair(Graphics2D g2, Rectangle2D dataArea, CategoryCrosshairState crosshairState) {
        if (isRangeCrosshairVisible()) {
            double y = getRangeCrosshairValue();
            Paint paint = getRangeCrosshairPaint();
            Stroke stroke = getRangeCrosshairStroke();
            drawRangeCrosshair(g2, dataArea, getOrientation(), y, getRangeAxisForDataset(crosshairState.getDatasetIndex()),
                    stroke, paint);
        }
    }

    private void drawOutline(Graphics2D g2, Rectangle2D dataArea) {
        if (getRenderer() != null) {
            getRenderer().drawOutline(g2, this, dataArea);
        } else {
            drawOutline(g2, dataArea);
        }
    }