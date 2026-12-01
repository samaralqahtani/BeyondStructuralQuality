protected List<NumberTick> refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    double lowerBoundVal = getAdjustedLowerBound();
    double upperBoundVal = getRange().getUpperBound();
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    if (shouldDecrementBeginCount(iBegCount, lowerBoundVal)) {
        iBegCount--;
    }

    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        for (int j = 0; j < jEndCount; j++) {
            double tickVal = calculateTickValue(i, j);
            if (tickVal > upperBoundVal) {
                return ticks;
            }
            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                String tickLabel = createTickLabel(i, j, tickVal);
                if (!tickLabel.isEmpty()) {
                    ticks.add(createNumberTick(tickVal, tickLabel, edge));
                }
            }
        }
    }
    return ticks;
}

private double getAdjustedLowerBound() {
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldDecrementBeginCount(int iBegCount, double lowerBoundVal) {
    return iBegCount == (int) Math.rint(switchedLog10(getRange().getUpperBound())) && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private double calculateTickValue(int i, int j) {
    if (this.smallLogFlag) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    }
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private String createTickLabel(int i, int j, double tickVal) {
    if (j == 0) {
        if (this.smallLogFlag) {
            return createSmallLogTickLabel(i, tickVal);
        }
        return createStandardTickLabel(i, tickVal);
    }
    return "";
}

private String createSmallLogTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else if (i >= 0) {
        return formatTickValue(tickVal);
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return this.numberFormatterObj.format(tickVal);
    }
}

private String createStandardTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "10^" + Math.abs(i);
    } else if (this.expTickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "1e" + Math.abs(i);
    } else {
        return formatTickValue(tickVal);
    }
}

private String formatTickValue(double tickVal) {
    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickVal);
    }
    return Long.toString((long) Math.rint(tickVal));
}

private NumberTick createNumberTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor = isVerticalTickLabels() ? TextAnchor.BOTTOM_CENTER : (edge == RectangleEdge.LEFT ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT);
    TextAnchor rotationAnchor = anchor;
    double angle = isVerticalTickLabels() ? (edge == RectangleEdge.LEFT ? -Math.PI / 2.0 : Math.PI / 2.0) : 0.0;
    return new NumberTick(tickVal, tickLabel, anchor, rotationAnchor, angle);
}