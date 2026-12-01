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
           Objects.equals(this.label, that.label) &&
           Objects.equals(this.labelFont, that.labelFont) &&
           Objects.equals(this.labelPaint, that.labelPaint) &&
           Objects.equals(this.labelInsets, that.labelInsets) &&
           this.labelAngle == that.labelAngle &&
           this.axisLineVisible == that.axisLineVisible &&
           Objects.equals(this.axisLineStroke, that.axisLineStroke) &&
           Objects.equals(this.axisLinePaint, that.axisLinePaint) &&
           this.tickLabelsVisible == that.tickLabelsVisible &&
           Objects.equals(this.tickLabelFont, that.tickLabelFont) &&
           Objects.equals(this.tickLabelPaint, that.tickLabelPaint) &&
           Objects.equals(this.tickLabelInsets, that.tickLabelInsets) &&
           this.tickMarksVisible == that.tickMarksVisible &&
           this.tickMarkInsideLength == that.tickMarkInsideLength &&
           this.tickMarkOutsideLength == that.tickMarkOutsideLength &&
           Objects.equals(this.tickMarkPaint, that.tickMarkPaint) &&
           Objects.equals(this.tickMarkStroke, that.tickMarkStroke) &&
           this.minorTickMarksVisible == that.minorTickMarksVisible &&
           this.minorTickMarkInsideLength == that.minorTickMarkInsideLength &&
           this.minorTickMarkOutsideLength == that.minorTickMarkOutsideLength &&
           this.fixedDimension == that.fixedDimension;
}