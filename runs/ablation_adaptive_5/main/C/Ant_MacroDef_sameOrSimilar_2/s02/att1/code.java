private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }
    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    if (name == null) {
        return other.name == null;
    }
    if (!name.equals(other.name)) {
        return false;
    }
    if (!same && hasSameLocation(other)) {
        return true;
    }

    return safeCompare(text, other.text)
        && hasEquivalentURI(other)
        && nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean hasSameLocation(MacroDef other) {
    return other.getLocation() != null
        && other.getLocation().equals(getLocation());
}

private boolean hasEquivalentURI(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();

    if (isCoreURI(uri)) {
        return isCoreURI(otherUri);
    }
    return uri.equals(otherUri);
}

private static boolean isCoreURI(String uri) {
    return uri == null
        || uri.length() == 0
        || ProjectHelper.ANT_CORE_URI.equals(uri);
}