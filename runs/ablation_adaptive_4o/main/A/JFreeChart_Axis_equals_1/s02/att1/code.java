@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof Axis)) {
        return false;
    }
    Axis that = (Axis) obj;

    return this.visible == that.visible &&
           this.labelAngle == that.labelAngle &&
           this.axisLineVisible == that.axisLineVisible &&
           this.tickLabelsVisible == that.tickLabelsVisible &&
           this.tickMarksVisible == that.tickMarksVisible &&
           this.tickMarkInsideLength == that.tickMarkInsideLength &&
           this.tickMarkOutsideLength == that.tickMarkOutsideLength &&
           this.minorTickMarksVisible == that.minorTickMarksVisible &&
           this.minorTickMarkInsideLength == that.minorTickMarkInsideLength &&
           this.minorTickMarkOutsideLength == that.minorTickMarkOutsideLength &&
           this.fixedDimension == that.fixedDimension &&
           areObjectsEqual(this.label, that.label) &&
           areObjectsEqual(this.labelFont, that.labelFont) &&
           arePaintsEqual(this.labelPaint, that.labelPaint) &&
           areObjectsEqual(this.labelInsets, that.labelInsets) &&
           areObjectsEqual(this.axisLineStroke, that.axisLineStroke) &&
           arePaintsEqual(this.axisLinePaint, that.axisLinePaint) &&
           areObjectsEqual(this.tickLabelFont, that.tickLabelFont) &&
           arePaintsEqual(this.tickLabelPaint, that.tickLabelPaint) &&
           areObjectsEqual(this.tickLabelInsets, that.tickLabelInsets) &&
           arePaintsEqual(this.tickMarkPaint, that.tickMarkPaint) &&
           areObjectsEqual(this.tickMarkStroke, that.tickMarkStroke);
}

private boolean areObjectsEqual(Object obj1, Object obj2) {
    return ObjectUtilities.equal(obj1, obj2);
}

private boolean arePaintsEqual(Paint paint1, Paint paint2) {
    return PaintUtilities.equal(paint1, paint2);
}