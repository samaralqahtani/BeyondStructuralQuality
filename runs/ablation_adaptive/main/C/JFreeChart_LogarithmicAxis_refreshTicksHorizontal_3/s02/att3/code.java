import java.util.ArrayList;
import java.util.List;

protected List<NumberTick> refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    Range range = getRange();

    double lowerBoundVal = getLowerBoundValue(range);
    double upperBoundVal = range.getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    adjustBeginningCount(iBegCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            double currentTickValue = calculateCurrentTickValue(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            if (currentTickValue > upperBoundVal) {
                return ticks;
            }
            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                String tickLabel = generateTickLabel(currentTickValue, i, j, upperBoundVal);
                ticks.add(createTick(currentTickValue, edge, tickLabel));
            }
        }
    }
    return ticks;
}

private double getLowerBoundValue(Range range) {
    double lowerBoundVal = range.getLowerBound();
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

private double calculateCurrentTickValue(int i, int j, boolean zeroTickFlag, double lowerBoundVal, double upperBoundVal) {
    double currentTickValue;
    if (zeroTickFlag) {
        --j;
    }
    currentTickValue = (i >= 0)
            ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    if (!zeroTickFlag) {
        if (Math.abs(currentTickValue - 1.0) < 0.0001
                && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            currentTickValue = 0.0;
            zeroTickFlag = true;
        }
    } else {
        zeroTickFlag = false;
    }
    return currentTickValue;
}

private String generateTickLabel(double currentTickValue, int i, int j, double upperBoundVal) {
    if (this.smallLogFlag) {
        if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
            if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
                this.numberFormatterObj.setMaximumFractionDigits(-i);
                return makeTickLabel(currentTickValue, true);
            }
        } else {
            if (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
                return makeTickLabel(currentTickValue);
            }
        }
    } else {
        if ((this.expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
            return makeTickLabel(currentTickValue);
        }
    }
    return "";
}

private NumberTick createTick(double currentTickValue, RectangleEdge edge, String tickLabel) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        if (edge == RectangleEdge.TOP) {
            angle = Math.PI / 2.0;
        } else {
            angle = -Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.TOP) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
        } else {
            anchor = TextAnchor.TOP_CENTER;
            rotationAnchor = TextAnchor.TOP_CENTER;
        }
    }

    return new NumberTick(new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
}