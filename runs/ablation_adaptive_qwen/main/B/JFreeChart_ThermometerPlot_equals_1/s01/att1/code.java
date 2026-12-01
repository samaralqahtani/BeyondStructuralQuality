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
    
    return isEqual(that);
}

private boolean isEqual(ThermometerPlot that) {
    // Compare primitive and object fields
    if (this.axisLocation != that.axisLocation ||
        this.lowerBound != that.lowerBound ||
        this.upperBound != that.upperBound ||
        this.units != that.units ||
        this.valueLocation != that.valueLocation ||
        this.showValueLines != that.showValueLines ||
        this.subrange != that.subrange ||
        this.followDataInSubranges != that.followDataInSubranges ||
        this.useSubrangePaint != that.useSubrangePaint ||
        this.bulbRadius != that.bulbRadius ||
        this.columnRadius != that.columnRadius ||
        this.gap != that.gap) {
        return false;
    }
    
    // Compare object fields using utility methods
    if (!ObjectUtilities.equal(this.rangeAxis, that.rangeAxis) ||
        !ObjectUtilities.equal(this.padding, that.padding) ||
        !ObjectUtilities.equal(this.thermometerStroke, that.thermometerStroke) ||
        !ObjectUtilities.equal(this.valueFont, that.valueFont) ||
        !ObjectUtilities.equal(this.valueFormat, that.valueFormat) ||
        !equal(this.subrangeInfo, that.subrangeInfo)) {
        return false;
    }
    
    // Compare paint fields
    if (!PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint) ||
        !PaintUtilities.equal(this.valuePaint, that.valuePaint) ||
        !PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint)) {
        return false;
    }
    
    // Compare subrange paint array
    for (int i = 0; i < this.subrangePaint.length; i++) {
        if (!PaintUtilities.equal(this.subrangePaint[i], that.subrangePaint[i])) {
            return false;
        }
    }
    
    return true;
}