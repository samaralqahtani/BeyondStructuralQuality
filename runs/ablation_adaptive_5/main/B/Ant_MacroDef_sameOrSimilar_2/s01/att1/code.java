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

    return hasSameConfiguration(other);
}

private boolean hasSameLocation(MacroDef other) {
    return other.getLocation() != null
        && other.getLocation().equals(getLocation());
}

private boolean hasSameConfiguration(MacroDef other) {
    return safeCompare(text, other.text)
        && haveEquivalentURIs(getURI(), other.getURI())
        && nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private static boolean haveEquivalentURIs(String first, String second) {
    if (isCoreURI(first)) {
        return isCoreURI(second);
    }
    return first.equals(second);
}

private static boolean isCoreURI(String uri) {
    return uri == null
        || uri.length() == 0
        || ProjectHelper.ANT_CORE_URI.equals(uri);
}