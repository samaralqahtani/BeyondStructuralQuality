private boolean sameOrSimilar(Object obj, boolean same) {
    if (this == obj) {
        return true;
    }

    if (!(obj instanceof MacroDef)) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    if (!safeCompare(name, other.name)) {
        return false;
    }

    if (isSimilarLocation(other, same)) {
        return true;
    }

    if (!safeCompare(text, other.text)) {
        return false;
    }

    if (!isSameOrCoreURI(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential)
            && attributes.equals(other.attributes)
            && elements.equals(other.elements);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same && safeCompare(getLocation(), other.getLocation());
}

private boolean isSameOrCoreURI(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();

    boolean isCoreUri = uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
    boolean isOtherCoreUri = otherUri == null || otherUri.isEmpty() || otherUri.equals(ProjectHelper.ANT_CORE_URI);

    return (isCoreUri && isOtherCoreUri) || safeCompare(uri, otherUri);
}

private static boolean safeCompare(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}