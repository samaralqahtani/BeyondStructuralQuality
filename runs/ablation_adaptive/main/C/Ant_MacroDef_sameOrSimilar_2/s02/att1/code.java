private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }
    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }
    MacroDef other = (MacroDef) obj;
    if (!compareNames(other) || !compareLocations(other, same) || !compareTexts(other) || !compareURIs(other) || !compareNestedSequentials(other) || !compareAttributes(other) || !compareElements(other)) {
        return false;
    }
    return true;
}

private boolean compareNames(MacroDef other) {
    return (name == null) ? other.name == null : name.equals(other.name);
}

private boolean compareLocations(MacroDef other, boolean same) {
    return other.getLocation() != null && other.getLocation().equals(getLocation()) && !same;
}

private boolean compareTexts(MacroDef other) {
    return (text == null) ? other.text == null : text.equals(other.text);
}

private boolean compareURIs(MacroDef other) {
    if (getURI() == null || getURI().equals("") || getURI().equals(ProjectHelper.ANT_CORE_URI)) {
        return other.getURI() == null || other.getURI().equals("") || other.getURI().equals(ProjectHelper.ANT_CORE_URI);
    } else {
        return getURI().equals(other.getURI());
    }
}

private boolean compareNestedSequentials(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential);
}

private boolean compareAttributes(MacroDef other) {
    return attributes.equals(other.attributes);
}

private boolean compareElements(MacroDef other) {
    return elements.equals(other.elements);
}