public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }
    ThermometerPlot that = (ThermometerPlot) obj;

    if (!super.equals(obj)) {
        return false;
    }

    return ObjectUtilities.equal(this.rangeAxis, that.rangeAxis)
            && this.axisLocation == that.axisLocation
            && Double.doubleToLongBits(this.lowerBound) == Double.doubleToLongBits(that.lowerBound)
            && Double.doubleToLongBits(this.upperBound) == Double.doubleToLongBits(that.upperBound)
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