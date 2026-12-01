public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof Axis)) {
        return false;
    }
    Axis that = (Axis) obj;

    return this.visible == that.visible &&
           Double.compare(this.labelAngle, that.labelAngle) == 0 &&
           this.axisLineVisible == that.axisLineVisible &&
           this.tickLabelsVisible == that.tickLabelsVisible &&
           this.tickMarksVisible == that.tickMarksVisible &&
           Float.compare(this.tickMarkInsideLength, that.tickMarkInsideLength) == 0 &&
           Float.compare(this.tickMarkOutsideLength, that.tickMarkOutsideLength) == 0 &&
           this.minorTickMarksVisible == that.minorTickMarksVisible &&
           Float.compare(this.minorTickMarkInsideLength, that.minorTickMarkInsideLength) == 0 &&
           Float.compare(this.minorTickMarkOutsideLength, that.minorTickMarkOutsideLength) == 0 &&
           Double.compare(this.fixedDimension, that.fixedDimension) == 0 &&
           ObjectUtilities.equal(this.label, that.label) &&
           ObjectUtilities.equal(this.labelFont, that.labelFont) &&
           PaintUtilities.equal(this.labelPaint, that.labelPaint) &&
           ObjectUtilities.equal(this.labelInsets, that.labelInsets) &&
           ObjectUtilities.equal(this.axisLineStroke, that.axisLineStroke) &&
           PaintUtilities.equal(this.axisLinePaint, that.axisLinePaint) &&
           ObjectUtilities.equal(this.tickLabelFont, that.tickLabelFont) &&
           PaintUtilities.equal(this.tickLabelPaint, that.tickLabelPaint) &&
           ObjectUtilities.equal(this.tickLabelInsets, that.tickLabelInsets) &&
           PaintUtilities.equal(this.tickMarkPaint, that.tickMarkPaint) &&
           ObjectUtilities.equal(this.tickMarkStroke, that.tickMarkStroke);
}