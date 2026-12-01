import java.util.ArrayList;
import java.util.List;

protected List<NumberTick> refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    double lowerBoundVal = getLowerBoundValue();
    double upperBoundVal = getRange().getUpperBound();
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    adjustBeginningCount(iBegCount, lowerBoundVal);
    boolean zeroTickFlag = false;

    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = calculateEndCount(i, iEndCount);
        for (int j = 0; j < jEndCount; j++) {
            if (zeroTickFlag) {
                --j;
            }
            double tickVal = calculateTickValue(i, j);
            String tickLabel = generateTickLabel(i, j, tickVal, zeroTickFlag);
            zeroTickFlag = updateZeroTickFlag(i, j, tickVal, zeroTickFlag);
            if (tickVal > upperBoundVal) {
                return ticks;
            }
            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                addTickToList(ticks, tickVal, tickLabel, edge);
            }
        }
    }
    return ticks;
}

private double getLowerBoundValue() {
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private void adjustBeginningCount(int iBegCount, double lowerBoundVal) {
    if (iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
}

private int calculateEndCount(int i, int iEndCount) {
    return (i == iEndCount) ? 1 : 10;
}

private double calculateTickValue(int i, int j) {
    return (this.smallLogFlag) ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private String generateTickLabel(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return (j == 0) ? generateFormattedTickLabel(i, tickVal) : "";
    } else {
        return (!zeroTickFlag && j == 0) ? generateFormattedTickLabel(i, tickVal) : "";
    }
}

private String generateFormattedTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return (i >= 0) ? formatTickLabel(tickVal) : formatFractionalTickLabel(i, tickVal);
    }
}

private String formatTickLabel(double tickVal) {
    NumberFormat format = getNumberFormatOverride();
    return (format != null) ? format.format(tickVal) : Long.toString((long) Math.rint(tickVal));
}

private String formatFractionalTickLabel(int i, double tickVal) {
    this.numberFormatterObj.setMaximumFractionDigits(-i);
    return this.numberFormatterObj.format(tickVal);
}

private boolean updateZeroTickFlag(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (!zeroTickFlag && j == 0 && i > 0 && Math.abs(tickVal - 1.0) < 0.0001) {
        return true;
    }
    return false;
}

private void addTickToList(List<NumberTick> ticks, double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.LEFT) ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
        rotationAnchor = anchor;
    }
    ticks.add(new NumberTick(new Double(tickVal), tickLabel, anchor, rotationAnchor, angle));
}