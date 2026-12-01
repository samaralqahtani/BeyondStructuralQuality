private boolean sameOrSimilar(Object obj, boolean same) {
    if (this == obj) {
        return true;
    }

    if (!(obj instanceof MacroDef)) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    return isNameEqual(other) &&
           isLocationSimilar(other, same) &&
           isTextEqual(other) &&
           isUriEqual(other) &&
           isNestedSequentialSimilar(other) &&
           isAttributesEqual(other) &&
           isElementsEqual(other);
}

private boolean isNameEqual(MacroDef other) {
    return safeCompare(name, other.name);
}

private boolean isLocationSimilar(MacroDef other, boolean same) {
    return !same && safeCompare(getLocation(), other.getLocation());
}

private boolean isTextEqual(MacroDef other) {
    return safeCompare(text, other.text);
}

private boolean isUriEqual(MacroDef other) {
    String thisUri = getURI();
    String otherUri = other.getURI();

    if (isCoreUri(thisUri)) {
        return isCoreUri(otherUri);
    }

    return safeCompare(thisUri, otherUri);
}

private boolean isCoreUri(String uri) {
    return uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
}

private boolean isNestedSequentialSimilar(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential);
}

private boolean isAttributesEqual(MacroDef other) {
    return attributes.equals(other.attributes);
}

private boolean isElementsEqual(MacroDef other) {
    return elements.equals(other.elements);
}

private static boolean safeCompare(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}