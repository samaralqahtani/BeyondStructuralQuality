protected List<NumberTick> refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();

    double lowerBoundVal = adjustLowerBound();
    double upperBoundVal = getRange().getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    adjustBegCount(iBegCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            double tickVal;
            String tickLabel;

            if (this.smallLogFlag) {
                tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
                tickLabel = generateTickLabelForSmallLog(i, j, tickVal);
            } else {
                tickVal = calculateTickValue(i, j, zeroTickFlag);
                tickLabel = generateTickLabelForNonSmallLog(i, j, tickVal, zeroTickFlag);
                zeroTickFlag = checkZeroTickFlag(i, j, tickVal, zeroTickFlag);
            }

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

private double adjustLowerBound() {
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private void adjustBegCount(int iBegCount, double lowerBoundVal) {
    if (iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
}

private double calculateTickValue(int i, int j, boolean zeroTickFlag) {
    if (zeroTickFlag) {
        --j;
    }
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private String generateTickLabelForSmallLog(int i, int j, double tickVal) {
    if (j == 0) {
        return generateTickLabel(i, tickVal);
    } else {
        return "";
    }
}

private String generateTickLabelForNonSmallLog(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (j == 0) {
        if (!zeroTickFlag) {
            return generateTickLabel(i, tickVal);
        } else {
            return "";
        }
    } else {
        return "";
    }
}

private boolean checkZeroTickFlag(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (j == 0 && !zeroTickFlag && i > iBegCount && i < iEndCount && Math.abs(tickVal - 1.0) < 0.0001) {
        tickVal = 0.0;
        return true;
    }
    return false;
}

private String generateTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return formatTickLabel(i, tickVal);
    }
}

private String formatTickLabel(int i, double tickVal) {
    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickVal);
    } else {
        return i >= 0 ? Long.toString((long) Math.rint(tickVal)) : formatFractionalTickLabel(i, tickVal);
    }
}

private String formatFractionalTickLabel(int i, double tickVal) {
    this.numberFormatterObj.setMaximumFractionDigits(-i);
    return this.numberFormatterObj.format(tickVal);
}

private NumberTick createNumberTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.LEFT) ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
        rotationAnchor = anchor;
        angle = 0.0;
    }

    return new NumberTick(new Double(tickVal), tickLabel, anchor, rotationAnchor, angle);
}