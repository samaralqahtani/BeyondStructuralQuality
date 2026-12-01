@Override
public boolean equals(Object obj) {
    if (obj == this) {
        return true;
    }
    if (!(obj instanceof ThermometerPlot)) {
        return false;
    }
    if (!super.equals(obj)) {
        return false;
    }

    ThermometerPlot that = (ThermometerPlot) obj;
    if (!hasEqualAxisConfiguration(that)) {
        return false;
    }
    if (!hasEqualThermometerAppearance(that)) {
        return false;
    }
    if (!hasEqualValueDisplay(that)) {
        return false;
    }
    if (!hasEqualSubrangeConfiguration(that)) {
        return false;
    }
    return hasEqualDimensionsAndPaints(that);
}

private boolean hasEqualAxisConfiguration(ThermometerPlot that) {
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
    return ObjectUtilities.equal(this.padding, that.padding);
}

private boolean hasEqualThermometerAppearance(ThermometerPlot that) {
    if (!ObjectUtilities.equal(
            this.thermometerStroke, that.thermometerStroke)) {
        return false;
    }
    if (!PaintUtilities.equal(
            this.thermometerPaint, that.thermometerPaint)) {
        return false;
    }
    return PaintUtilities.equal(this.mercuryPaint, that.mercuryPaint);
}

private boolean hasEqualValueDisplay(ThermometerPlot that) {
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
    return this.showValueLines == that.showValueLines;
}

private boolean hasEqualSubrangeConfiguration(ThermometerPlot that) {
    if (this.subrange != that.subrange) {
        return false;
    }
    if (this.followDataInSubranges != that.followDataInSubranges) {
        return false;
    }
    if (!equal(this.subrangeInfo, that.subrangeInfo)) {
        return false;
    }
    return this.useSubrangePaint == that.useSubrangePaint;
}

private boolean hasEqualDimensionsAndPaints(ThermometerPlot that) {
    if (this.bulbRadius != that.bulbRadius) {
        return false;
    }
    if (this.columnRadius != that.columnRadius) {
        return false;
    }
    if (this.gap != that.gap) {
        return false;
    }
    return hasEqualSubrangePaints(that);
}

private boolean hasEqualSubrangePaints(ThermometerPlot that) {
    for (int i = 0; i < this.subrangePaint.length; i++) {
        if (!PaintUtilities.equal(
                this.subrangePaint[i], that.subrangePaint[i])) {
            return false;
        }
    }
    return true;
}