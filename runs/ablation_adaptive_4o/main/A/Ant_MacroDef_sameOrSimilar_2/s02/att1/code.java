private boolean sameOrSimilar(Object obj, boolean same) {
    if (this == obj) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    if (!isEqual(name, other.name)) {
        return false;
    }

    if (isSimilarLocation(other, same)) {
        return true;
    }

    if (!isEqual(text, other.text)) {
        return false;
    }

    if (!isEqualURI(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential) &&
           attributes.equals(other.attributes) &&
           elements.equals(other.elements);
}

private boolean isEqual(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same && isEqual(other.getLocation(), getLocation());
}

private boolean isEqualURI(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();

    boolean isDefaultURI = uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
    boolean isOtherDefaultURI = otherUri == null || otherUri.isEmpty() || otherUri.equals(ProjectHelper.ANT_CORE_URI);

    return isDefaultURI ? isOtherDefaultURI : uri.equals(otherUri);
}