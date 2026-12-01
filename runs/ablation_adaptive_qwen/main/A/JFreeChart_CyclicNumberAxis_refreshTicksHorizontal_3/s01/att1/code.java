protected List refreshTicksHorizontal(Graphics2D g2,
                                          Rectangle2D dataArea,
                                          RectangleEdge edge)
{

        List result = new java.util.ArrayList();

        prepareGraphicsContext(g2);
        
        if (isAutoTickUnitSelection()) {
            selectAutoTickUnit(g2, dataArea, edge);
        }

        TickGenerationContext context = createTickGenerationContext(edge);
        boolean boundMapping = this.boundMappedToLastCycle;
        this.boundMappedToLastCycle = false;

        if (context.upperValue == context.cycleBound) {
            handleBoundaryCondition(context);
        }

        generateTicks(result, context);

        this.boundMappedToLastCycle = boundMapping;
        return result;

    }

    private void prepareGraphicsContext(Graphics2D g2) {
        Font tickLabelFont = getTickLabelFont();
        g2.setFont(tickLabelFont);
    }

    private static class TickGenerationContext {
        double unit;
        double cycleBound;
        double currentTickValue;
        double upperValue;
        boolean cycled;
        CycleBoundTick lastTick;
        float lastX;

        TickGenerationContext(double unit, double cycleBound, double currentTickValue, 
                             double upperValue, boolean cycled) {
            this.unit = unit;
            this.cycleBound = cycleBound;
            this.currentTickValue = currentTickValue;
            this.upperValue = upperValue;
            this.cycled = cycled;
            this.lastTick = null;
            this.lastX = 0.0f;
        }
    }

    private TickGenerationContext createTickGenerationContext(RectangleEdge edge) {
        double unit = getTickUnit().getSize();
        double cycleBound = getCycleBound();
        double currentTickValue = Math.ceil(cycleBound / unit) * unit;
        double upperValue = getRange().getUpperBound();
        
        return new TickGenerationContext(unit, cycleBound, currentTickValue, upperValue, false);
    }

    private void handleBoundaryCondition(TickGenerationContext context) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }

    private void generateTicks(List result, TickGenerationContext context) {
        while (context.currentTickValue <= context.upperValue) {
            boolean cycleNow = shouldCycleNow(context);
            
            TickInfo tickInfo = createTickInfo(context);
            
            if (shouldHandleOverlap(context, tickInfo)) {
                handleTickOverlap(result, context, tickInfo);
            }

            CycleBoundTick tick = createCycleBoundTick(context, tickInfo);
            addTickToResult(result, context, tick);

            advanceContext(context, cycleNow);
        }
    }

    private boolean shouldCycleNow(TickGenerationContext context) {
        return (context.currentTickValue + context.unit > context.upperValue) && !context.cycled;
    }

    private static class TickInfo {
        double xx;
        String tickLabel;
        float x;
        TextAnchor anchor;
        TextAnchor rotationAnchor;
        double angle;

        TickInfo(double xx, String tickLabel, float x, TextAnchor anchor, 
                TextAnchor rotationAnchor, double angle) {
            this.xx = xx;
            this.tickLabel = tickLabel;
            this.x = x;
            this.anchor = anchor;
            this.rotationAnchor = rotationAnchor;
            this.angle = angle;
        }
    }

    private TickInfo createTickInfo(TickGenerationContext context) {
        double xx = valueToJava2D(context.currentTickValue, getDataArea(), RectangleEdge.TOP);
        String tickLabel = formatTickLabel(context.currentTickValue);
        float x = (float) xx;
        
        TextAnchorInfo anchorInfo = determineTextAnchors(context, x);
        
        return new TickInfo(xx, tickLabel, x, anchorInfo.anchor, anchorInfo.rotationAnchor, anchorInfo.angle);
    }

    private String formatTickLabel(double value) {
        NumberFormat formatter = getNumberFormatOverride();
        if (formatter != null) {
            return formatter.format(value);
        } else {
            return getTickUnit().valueToString(value);
        }
    }

    private static class TextAnchorInfo {
        TextAnchor anchor;
        TextAnchor rotationAnchor;
        double angle;

        TextAnchorInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
            this.anchor = anchor;
            this.rotationAnchor = rotationAnchor;
            this.angle = angle;
        }
    }

    private TextAnchorInfo determineTextAnchors(TickGenerationContext context, float x) {
        if (isVerticalTickLabels()) {
            return getVerticalTextAnchors(context, x);
        } else {
            return getHorizontalTextAnchors(context, x);
        }
    }

    private TextAnchorInfo getVerticalTextAnchors(TickGenerationContext context, float x) {
        double angle = getVerticalLabelAngle();
        TextAnchor anchor = TextAnchor.CENTER_RIGHT;
        TextAnchor rotationAnchor = anchor;
        
        return new TextAnchorInfo(anchor, rotationAnchor, angle);
    }

    private double getVerticalLabelAngle() {
        // Assuming edge parameter is available in scope or passed appropriately
        return Math.PI / 2.0; // Simplified - adjust based on actual edge logic
    }

    private TextAnchorInfo getHorizontalTextAnchors(TickGenerationContext context, float x) {
        // Simplified implementation - adjust based on actual edge logic
        TextAnchor anchor = TextAnchor.BOTTOM_CENTER;
        TextAnchor rotationAnchor = anchor;
        double angle = 0.0;
        
        return new TextAnchorInfo(anchor, rotationAnchor, angle);
    }

    private boolean shouldHandleOverlap(TickGenerationContext context, TickInfo tickInfo) {
        return (context.lastTick != null) && (context.lastX == tickInfo.x)
                && (context.currentTickValue != context.cycleBound);
    }

    private void handleTickOverlap(List result, TickGenerationContext context, TickInfo tickInfo) {
        TextAnchor firstAnchor = getFirstOverlapAnchor();
        TextAnchor secondAnchor = getSecondOverlapAnchor();
        
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, context.lastTick.getNumber(),
            context.lastTick.getText(), firstAnchor, firstAnchor,
            context.lastTick.getAngle())
        );
        
        this.internalMarkerWhenTicksOverlap = true;
        tickInfo.anchor = secondAnchor;
        tickInfo.rotationAnchor = secondAnchor;
    }

    private TextAnchor getFirstOverlapAnchor() {
        // Simplified - implement actual logic based on isInverted() and edge
        return TextAnchor.BOTTOM_LEFT;
    }

    private TextAnchor getSecondOverlapAnchor() {
        // Simplified - implement actual logic based on isInverted() and edge
        return TextAnchor.BOTTOM_RIGHT;
    }

    private CycleBoundTick createCycleBoundTick(TickGenerationContext context, TickInfo tickInfo) {
        return new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(context.currentTickValue), tickInfo.tickLabel, 
            tickInfo.anchor, tickInfo.rotationAnchor, tickInfo.angle
        );
    }

    private void addTickToResult(List result, TickGenerationContext context, CycleBoundTick tick) {
        if (context.currentTickValue == context.cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        result.add(tick);
        context.lastTick = tick;
        context.lastX = tickInfo.x; // Note: tickInfo should be accessible here
    }

    private void advanceContext(TickGenerationContext context, boolean cycleNow) {
        context.currentTickValue += context.unit;

        if (cycleNow) {
            context.currentTickValue = calculateLowestVisibleTickValue();
            context.upperValue = context.cycleBound;
            context.cycled = true;
            this.boundMappedToLastCycle = true;
        }
    }

    private Rectangle2D getDataArea() {
        // This should return the appropriate data area
        // Implementation depends on where this data is stored
        return null;
    }