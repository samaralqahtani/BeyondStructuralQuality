private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    if (!compareNames(other)) {
        return false;
    }

    if (isSameLocation(other) && !same) {
        return true;
    }

    if (!compareTexts(other) || !compareURIs(other)) {
        return false;
    }

    return isSimilarNestedSequential(other) && attributes.equals(other.attributes) && elements.equals(other.elements);
}

private boolean compareNames(MacroDef other) {
    return (name == null) ? other.name == null : name.equals(other.name);
}

private boolean isSameLocation(MacroDef other) {
    return other.getLocation() != null && other.getLocation().equals(getLocation());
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

private boolean isSimilarNestedSequential(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential);
}