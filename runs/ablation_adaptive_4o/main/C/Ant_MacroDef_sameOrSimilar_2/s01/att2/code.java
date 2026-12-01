private boolean sameOrSimilar(Object obj, boolean same) {
    if (this == obj) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    if (!safeCompare(name, other.name)) {
        return false;
    }

    if (!same && hasSameLocation(other)) {
        return true;
    }

    if (!safeCompare(text, other.text)) {
        return false;
    }

    if (!isSameOrDefaultURI(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential) &&
           attributes.equals(other.attributes) &&
           elements.equals(other.elements);
}

private boolean hasSameLocation(MacroDef other) {
    return other.getLocation() != null && other.getLocation().equals(getLocation());
}

private boolean isSameOrDefaultURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();

    boolean isDefaultURI = isDefaultOrCoreURI(thisURI);
    boolean isOtherDefaultURI = isDefaultOrCoreURI(otherURI);

    if (isDefaultURI) {
        return isOtherDefaultURI;
    }

    return thisURI.equals(otherURI);
}

private boolean isDefaultOrCoreURI(String uri) {
    return uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
}