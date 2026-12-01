private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }
    if (obj == null || obj.getClass() != getClass()) {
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

    return java.util.Objects.equals(text, other.text)
        && hasEquivalentUri(other)
        && nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean hasSameLocation(MacroDef other) {
    Object otherLocation = other.getLocation();
    return otherLocation != null && otherLocation.equals(getLocation());
}

private boolean hasEquivalentUri(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();

    if (isDefaultUri(uri)) {
        return isDefaultUri(otherUri);
    }
    return uri.equals(otherUri);
}

private boolean isDefaultUri(String uri) {
    return uri == null
        || uri.isEmpty()
        || ProjectHelper.ANT_CORE_URI.equals(uri);
}