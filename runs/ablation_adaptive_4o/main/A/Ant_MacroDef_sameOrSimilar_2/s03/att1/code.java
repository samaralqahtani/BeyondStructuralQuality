private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    if (!isNameEqual(other)) {
        return false;
    }

    if (isSimilarLocation(other, same)) {
        return true;
    }

    if (!isTextEqual(other)) {
        return false;
    }

    if (!isURIEqual(other)) {
        return false;
    }

    return isNestedSequentialSimilar(other) && isAttributesEqual(other) && isElementsEqual(other);
}

private boolean isNameEqual(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same && other.getLocation() != null && other.getLocation().equals(getLocation());
}

private boolean isTextEqual(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean isURIEqual(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();

    boolean isDefaultURI = uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
    boolean isOtherDefaultURI = otherUri == null || otherUri.isEmpty() || otherUri.equals(ProjectHelper.ANT_CORE_URI);

    return isDefaultURI ? isOtherDefaultURI : uri.equals(otherUri);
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