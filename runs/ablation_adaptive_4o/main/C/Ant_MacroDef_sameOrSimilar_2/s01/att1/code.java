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

    boolean isDefaultURI = thisURI == null || thisURI.isEmpty() || thisURI.equals(ProjectHelper.ANT_CORE_URI);
    boolean isOtherDefaultURI = otherURI == null || otherURI.isEmpty() || otherURI.equals(ProjectHelper.ANT_CORE_URI);

    if (isDefaultURI) {
        return isOtherDefaultURI;
    }

    return thisURI.equals(otherURI);
}

private static boolean safeCompare(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}