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
        int jEndCount = determineEndCount(i, iEndCount);
        for (int j = 0; j < jEndCount; j++) {
            if (this.smallLogFlag) {
                handleSmallLogFlag(ticks, i, j, upperBoundVal, lowerBoundVal);
            } else {
                zeroTickFlag = handleNonSmallLogFlag(ticks, i, j, upperBoundVal, lowerBoundVal, zeroTickFlag, edge);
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

private int determineEndCount(int i, int iEndCount) {
    return (i == iEndCount) ? 1 : 10;
}

private void handleSmallLogFlag(List<NumberTick> ticks, int i, int j, double upperBoundVal, double lowerBoundVal) {
    double tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
    if (j == 0) {
        String tickLabel = generateTickLabel(i, tickVal);
        addTick(ticks, tickVal, tickLabel, upperBoundVal, lowerBoundVal);
    }
}

private boolean handleNonSmallLogFlag(List<NumberTick> ticks, int i, int j, double upperBoundVal, double lowerBoundVal, boolean zeroTickFlag, RectangleEdge edge) {
    if (zeroTickFlag) {
        --j;
    }
    double tickVal = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    if (j == 0) {
        if (!zeroTickFlag) {
            zeroTickFlag = handleNonZeroTickFlag(ticks, i, tickVal, upperBoundVal, lowerBoundVal);
        } else {
            zeroTickFlag = false;
        }
    }
    return zeroTickFlag;
}

private boolean handleNonZeroTickFlag(List<NumberTick> ticks, int i, double tickVal, double upperBoundVal, double lowerBoundVal) {
    boolean zeroTickFlag = false;
    if (i > iBegCount && i < iEndCount && Math.abs(tickVal - 1.0) < 0.0001) {
        tickVal = 0.0;
        zeroTickFlag = true;
        addTick(ticks, tickVal, "0", upperBoundVal, lowerBoundVal);
    } else {
        String tickLabel = generateTickLabel(i, tickVal);
        addTick(ticks, tickVal, tickLabel, upperBoundVal, lowerBoundVal);
    }
    return zeroTickFlag;
}

private String generateTickLabel(int i, double tickVal) {
    String tickLabel;
    if (this.log10TickLabelsFlag) {
        tickLabel = "10^" + i;
    } else if (this.expTickLabelsFlag) {
        tickLabel = "1e" + i;
    } else {
        tickLabel = formatTickLabel(i, tickVal);
    }
    return tickLabel;
}

private String formatTickLabel(int i, double tickVal) {
    String tickLabel;
    NumberFormat format = getNumberFormatOverride();
    if (i >= 0) {
        tickLabel = (format != null) ? format.format(tickVal) : Long.toString((long) Math.rint(tickVal));
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        tickLabel = this.numberFormatterObj.format(tickVal);
    }
    return tickLabel;
}

private void addTick(List<NumberTick> ticks, double tickVal, String tickLabel, double upperBoundVal, double lowerBoundVal) {
    if (tickVal > upperBoundVal) {
        return;
    }
    if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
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
}