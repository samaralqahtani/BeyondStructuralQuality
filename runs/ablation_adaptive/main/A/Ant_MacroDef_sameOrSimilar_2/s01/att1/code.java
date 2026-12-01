private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this || isSimilarLocation(obj, same)) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    return isSameName(other) && isSameText(other) && isSameURI(other) && hasSameAttributesAndElements(other);
}

private boolean isSameName(MacroDef other) {
    return (name == null) ? other.name == null : name.equals(other.name);
}

private boolean isSameText(MacroDef other) {
    return (text == null) ? other.text == null : text.equals(other.text);
}

private boolean isSameURI(MacroDef other) {
    if (getURI() == null || getURI().isEmpty() || getURI().equals(ProjectHelper.ANT_CORE_URI)) {
        return other.getURI() == null || other.getURI().isEmpty() || other.getURI().equals(ProjectHelper.ANT_CORE_URI);
    }
    return getURI().equals(other.getURI());
}

private boolean hasSameAttributesAndElements(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential) && attributes.equals(other.attributes) && elements.equals(other.elements);
}

private boolean isSimilarLocation(Object obj, boolean same) {
    MacroDef other = (MacroDef) obj;
    return other.getLocation() != null && other.getLocation().equals(getLocation()) && !same;
}