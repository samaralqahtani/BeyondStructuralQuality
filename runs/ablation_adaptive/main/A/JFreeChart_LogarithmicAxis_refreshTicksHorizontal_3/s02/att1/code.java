protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new ArrayList();
    Range range = getRange();
    double lowerBoundVal = getLowerBoundValue(range);
    double upperBoundVal = range.getUpperBound();
    int iBegCount = getBegCount(lowerBoundVal);
    int iEndCount = getEndCount(upperBoundVal);
    iBegCount = adjustBegCount(iBegCount, iEndCount, lowerBoundVal);
    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            double currentTickValue;
            String tickLabel;
            if (this.smallLogFlag) {
                currentTickValue = getSmallLogTickValue(i, j);
                tickLabel = getSmallLogTickLabel(i, j, currentTickValue, upperBoundVal);
            } else {
                TickValueAndFlag tvaf = getTickValueAndFlag(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
                currentTickValue = tvaf.tickValue;
                zeroTickFlag = tvaf.zeroTickFlag;
                tickLabel = getTickLabel(i, j, currentTickValue, upperBoundVal);
            }
            if (currentTickValue > upperBoundVal) {
                return ticks;
            }
            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                Tick tick = createTick(currentTickValue, tickLabel, edge);
                ticks.add(tick);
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

private int getBegCount(double lowerBoundVal) {
    return (int) Math.rint(switchedLog10(lowerBoundVal));
}

private int getEndCount(double upperBoundVal) {
    return (int) Math.rint(switchedLog10(upperBoundVal));
}

private int adjustBegCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
    return iBegCount;
}

private double getSmallLogTickValue(int i, int j) {
    return Math.pow(10, i) + (Math.pow(10, i) * j);
}

private String getSmallLogTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            return makeTickLabel(currentTickValue, true);
        } else {
            return "";
        }
    } else {
        return (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) ? makeTickLabel(currentTickValue) : "";
    }
}

private TickValueAndFlag getTickValueAndFlag(int i, int j, double lowerBoundVal, double upperBoundVal, boolean zeroTickFlag) {
    double currentTickValue;
    if (zeroTickFlag) {
        --j;
    }
    currentTickValue = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j) : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    if (!zeroTickFlag) {
        if (Math.abs(currentTickValue - 1.0) < 0.0001 && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            currentTickValue = 0.0;
            zeroTickFlag = true;
        }
    } else {
        zeroTickFlag = false;
    }
    return new TickValueAndFlag(currentTickValue, zeroTickFlag);
}

private String getTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    return ((this.expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) ? makeTickLabel(currentTickValue) : "";
}

private Tick createTick(double currentTickValue, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
        rotationAnchor = anchor;
    }
    return new NumberTick(new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
}

private class TickValueAndFlag {
    public double tickValue;
    public boolean zeroTickFlag;

    public TickValueAndFlag(double tickValue, boolean zeroTickFlag) {
        this.tickValue = tickValue;
        this.zeroTickFlag = zeroTickFlag;
    }
}