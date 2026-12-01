private boolean sameOrSimilar(Object obj, boolean same) {
    if (isSameInstance(obj) || isInvalidComparison(obj)) {
        return isSameInstance(obj);
    }

    MacroDef other = (MacroDef) obj;

    if (!isNameEqual(other) || !isLocationSimilar(other, same)) {
        return false;
    }

    if (!isTextEqual(other) || !isUriEqual(other)) {
        return false;
    }

    return areNestedElementsEqual(other);
}

private boolean isSameInstance(Object obj) {
    return obj == this;
}

private boolean isInvalidComparison(Object obj) {
    return obj == null || !obj.getClass().equals(getClass());
}

private boolean isNameEqual(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isLocationSimilar(MacroDef other, boolean same) {
    return !same && other.getLocation() != null && other.getLocation().equals(getLocation());
}

private boolean isTextEqual(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean isUriEqual(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();
    boolean isDefaultUri = uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
    boolean isOtherDefaultUri = otherUri == null || otherUri.isEmpty() || otherUri.equals(ProjectHelper.ANT_CORE_URI);

    return isDefaultUri ? isOtherDefaultUri : uri.equals(otherUri);
}

private boolean areNestedElementsEqual(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential) &&
           attributes.equals(other.attributes) &&
           elements.equals(other.elements);
}