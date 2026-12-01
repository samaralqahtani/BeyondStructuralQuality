public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof Axis)) {
        return false;
    }

    Axis that = (Axis) obj;
    return hasEqualLabelAttributes(that)
        && hasEqualAxisLineAttributes(that)
        && hasEqualTickLabelAttributes(that)
        && hasEqualTickMarkAttributes(that)
        && hasEqualMinorTickMarkAttributes(that)
        && this.fixedDimension == that.fixedDimension;
}

private boolean hasEqualLabelAttributes(Axis that) {
    return this.visible == that.visible
        && ObjectUtilities.equal(this.label, that.label)
        && ObjectUtilities.equal(this.labelFont, that.labelFont)
        && PaintUtilities.equal(this.labelPaint, that.labelPaint)
        && ObjectUtilities.equal(this.labelInsets, that.labelInsets)
        && this.labelAngle == that.labelAngle;
}

private boolean hasEqualAxisLineAttributes(Axis that) {
    return this.axisLineVisible == that.axisLineVisible
        && ObjectUtilities.equal(
            this.axisLineStroke, that.axisLineStroke
        )
        && PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint);
}

private boolean hasEqualTickLabelAttributes(Axis that) {
    return this.tickLabelsVisible == that.tickLabelsVisible
        && ObjectUtilities.equal(
            this.tickLabelFont, that.tickLabelFont
        )
        && PaintUtilities.equal(
            this.tickLabelPaint, that.tickLabelPaint
        )
        && ObjectUtilities.equal(
            this.tickLabelInsets, that.tickLabelInsets
        );
}

private boolean hasEqualTickMarkAttributes(Axis that) {
    return this.tickMarksVisible == that.tickMarksVisible
        && this.tickMarkInsideLength == that.tickMarkInsideLength
        && this.tickMarkOutsideLength == that.tickMarkOutsideLength
        && PaintUtilities.equal(this.tickMarkPaint, that.tickMarkPaint)
        && ObjectUtilities.equal(
            this.tickMarkStroke, that.tickMarkStroke
        );
}

private boolean hasEqualMinorTickMarkAttributes(Axis that) {
    return this.minorTickMarksVisible == that.minorTickMarksVisible
        && this.minorTickMarkInsideLength
            == that.minorTickMarkInsideLength
        && this.minorTickMarkOutsideLength
            == that.minorTickMarkOutsideLength;
}