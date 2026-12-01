public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof Axis)) {
        return false;
    }

    Axis that = (Axis) obj;
    return hasEqualLabelProperties(that)
        && hasEqualAxisLineProperties(that)
        && hasEqualTickLabelProperties(that)
        && hasEqualMajorTickMarkProperties(that)
        && hasEqualMinorTickMarkProperties(that)
        && this.fixedDimension == that.fixedDimension;
}

private boolean hasEqualLabelProperties(Axis that) {
    if (this.visible != that.visible) {
        return false;
    }
    if (!ObjectUtilities.equal(this.label, that.label)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.labelFont, that.labelFont)) {
        return false;
    }
    if (!PaintUtilities.equal(this.labelPaint, that.labelPaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.labelInsets, that.labelInsets)) {
        return false;
    }
    return this.labelAngle == that.labelAngle;
}

private boolean hasEqualAxisLineProperties(Axis that) {
    if (this.axisLineVisible != that.axisLineVisible) {
        return false;
    }
    if (!ObjectUtilities.equal(this.axisLineStroke, that.axisLineStroke)) {
        return false;
    }
    return PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint);
}

private boolean hasEqualTickLabelProperties(Axis that) {
    if (this.tickLabelsVisible != that.tickLabelsVisible) {
        return false;
    }
    if (!ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont)) {
        return false;
    }
    if (!PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint)) {
        return false;
    }
    return ObjectUtilities.equal(
        this.tickLabelInsets, that.tickLabelInsets
    );
}

private boolean hasEqualMajorTickMarkProperties(Axis that) {
    if (this.tickMarksVisible != that.tickMarksVisible) {
        return false;
    }
    if (this.tickMarkInsideLength != that.tickMarkInsideLength) {
        return false;
    }
    if (this.tickMarkOutsideLength != that.tickMarkOutsideLength) {
        return false;
    }
    if (!PaintUtilities.equal(this.tickMarkPaint, that.tickMarkPaint)) {
        return false;
    }
    return ObjectUtilities.equal(this.tickMarkStroke, that.tickMarkStroke);
}

private boolean hasEqualMinorTickMarkProperties(Axis that) {
    if (this.minorTickMarksVisible != that.minorTickMarksVisible) {
        return false;
    }
    if (this.minorTickMarkInsideLength
            != that.minorTickMarkInsideLength) {
        return false;
    }
    return this.minorTickMarkOutsideLength
        == that.minorTickMarkOutsideLength;
}