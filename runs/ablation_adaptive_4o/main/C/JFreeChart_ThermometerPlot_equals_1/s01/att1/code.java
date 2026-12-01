@Override
public boolean equals(Object obj) {
    if (this == obj) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }
    ThermometerPlot that = (ThermometerPlot) obj;

    return super.equals(obj)
            && ObjectUtilities.equal(this.rangeAxis, that.rangeAxis)
            && this.axisLocation == that.axisLocation
            && Double.compare(this.lowerBound, that.lowerBound) == 0
            && Double.compare(this.upperBound, that.upperBound) == 0
            && ObjectUtilities.equal(this.padding, that.padding)
            && ObjectUtilities.equal(this.thermometerStroke, that.thermometerStroke)
            && PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint)
            && this.units == that.units
            && this.valueLocation == that.valueLocation
            && ObjectUtilities.equal(this.valueFont, that.valueFont)
            && PaintUtilities.equal(this.valuePaint, that.valuePaint)
            && ObjectUtilities.equal(this.valueFormat, that.valueFormat)
            && PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint)
            && this.showValueLines == that.showValueLines
            && this.subrange == that.subrange
            && this.followDataInSubranges == that.followDataInSubranges
            && equal(this.subrangeInfo, that.subrangeInfo)
            && this.useSubrangePaint == that.useSubrangePaint
            && this.bulbRadius == that.bulbRadius
            && this.columnRadius == that.columnRadius
            && this.gap == that.gap
            && Arrays.equals(this.subrangePaint, that.subrangePaint);
}