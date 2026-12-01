protected List<NumberTick> refreshTicksVertical(Graphics2D g2,
                                                Rectangle2D dataArea,
                                                RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    Range range = getRange();
    double lowerBoundVal = adjustForSmallLogFlag(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();
    int iBegCount = calculateBegCount(lowerBoundVal);
    int iEndCount = calculateEndCount(upperBoundVal);

    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = calculateEndCount(i, iEndCount);
        for (int j = 0; j < jEndCount; j++) {
            double tickVal = calculateTickValue(i, j);
            String tickLabel = generateTickLabel(i, j, tickVal);
            if (tickVal > upperBoundVal) {
                return ticks;
            }
            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createNumberTick(tickVal, tickLabel, edge));
            }
        }
    }
    return ticks;
}

private double adjustForSmallLogFlag(double value) {
    return this.smallLogFlag && value < SMALL_LOG_VALUE ? SMALL_LOG_VALUE : value;
}

private int calculateBegCount(double lowerBoundVal) {
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    return iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal ? --iBegCount : iBegCount;
}

private int calculateEndCount(double upperBoundVal) {
    return (int) Math.rint(switchedLog10(upperBoundVal));
}

private int calculateEndCount(int i, int iEndCount) {
    return i == iEndCount ? 1 : 10;
}

private double calculateTickValue(int i, int j) {
    return this.smallLogFlag ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private String generateTickLabel(int i, int j, double tickVal) {
    return j == 0 ? createTickLabel(i, tickVal) : "";
}

private String createTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return i >= 0 ? formatTickLabel(tickVal) : this.numberFormatterObj.format(tickVal);
    }
}

private String formatTickLabel(double tickVal) {
    NumberFormat format = getNumberFormatOverride();
    return format != null ? format.format(tickVal) : Long.toString((long) Math.rint(tickVal));
}

private NumberTick createNumberTick(double tickVal, String tickLabel, RectangleEdge edge) {
    return new NumberTick(new Double(tickVal), tickLabel, getAnchor(edge), getRotationAnchor(edge), getAngle(edge));
}

private TextAnchor getAnchor(RectangleEdge edge) {
    return isVerticalTickLabels() ? TextAnchor.BOTTOM_CENTER : (edge == RectangleEdge.LEFT ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT);
}

private TextAnchor getRotationAnchor(RectangleEdge edge) {
    return isVerticalTickLabels() ? TextAnchor.BOTTOM_CENTER : (edge == RectangleEdge.LEFT ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT);
}

private double getAngle(RectangleEdge edge) {
    return isVerticalTickLabels() ? (edge == RectangleEdge.LEFT ? -Math.PI / 2.0 : Math.PI / 2.0) : 0.0;
}