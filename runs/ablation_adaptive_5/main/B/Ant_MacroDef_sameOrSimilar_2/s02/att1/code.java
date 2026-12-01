private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }
    if (!isSameDefinitionType(obj)) {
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

    return hasEquivalentDefinition(other);
}

private boolean isSameDefinitionType(Object obj) {
    return obj != null && obj.getClass().equals(getClass());
}

private boolean hasSameLocation(MacroDef other) {
    return other.getLocation() != null
        && other.getLocation().equals(getLocation());
}

private boolean hasEquivalentDefinition(MacroDef other) {
    if (!safeCompare(text, other.text)) {
        return false;
    }
    if (!hasEquivalentURI(other)) {
        return false;
    }
    if (!nestedSequential.similar(other.nestedSequential)) {
        return false;
    }
    if (!attributes.equals(other.attributes)) {
        return false;
    }
    return elements.equals(other.elements);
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
        || uri.equals("")
        || uri.equals(ProjectHelper.ANT_CORE_URI);
}