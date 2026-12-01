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
    return equalsInternal(that);
}

private boolean equalsInternal(ThermometerPlot that) {
    // check primary fields
    if (!ObjectUtilities.equal(this.rangeAxis, that.rangeAxis)) {
        return false;
    }
    if (this.axisLocation != that.axisLocation) {
        return false;
    }
    if (this.lowerBound != that.lowerBound) {
        return false;
    }
    if (this.upperBound != that.upperBound) {
        return false;
    }
    if (!ObjectUtilities.equal(this.padding, that.padding)) {
        return false;
    }

    // check thermometer properties
    if (!ObjectUtilities.equal(this.thermometerStroke, that.thermometerStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(this.thermometerPaint, that.thermometerPaint)) {
        return false;
    }

    // check units and value display
    if (this.units != that.units) {
        return false;
    }
    if (this.valueLocation != that.valueLocation) {
        return false;
    }
    if (!ObjectUtilities.equal(this.valueFont, that.valueFont)) {
        return false;
    }
    if (!PaintUtilities.equal(this.valuePaint, that.valuePaint)) {
        return false;
    }
    if (!ObjectUtilities.equal(this.valueFormat, that.valueFormat)) {
        return false;
    }
    if (!PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint)) {
        return false;
    }
    if (this.showValueLines != that.showValueLines) {
        return false;
    }

    // check subrange settings
    if (this.subrange != that.subrange) {
        return false;
    }
    if (this.followDataInSubranges != that.followDataInSubranges) {
        return false;
    }
    if (!equal(this.subrangeInfo, that.subrangeInfo)) {
        return false;
    }
    if (this.useSubrangePaint != that.useSubrangePaint) {
        return false;
    }

    // check dimension fields
    if (this.bulbRadius != that.bulbRadius) {
        return false;
    }
    if (this.columnRadius != that.columnRadius) {
        return false;
    }
    if (this.gap != that.gap) {
        return false;
    }

    // check subrange paint array
    for (int i = 0; i < this.subrangePaint.length; i++) {
        if (!PaintUtilities.equal(this.subrangePaint[i], that.subrangePaint[i])) {
            return false;
        }
    }

    return true;
}