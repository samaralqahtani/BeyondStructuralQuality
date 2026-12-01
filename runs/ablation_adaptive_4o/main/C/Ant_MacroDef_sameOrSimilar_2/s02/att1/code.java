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

    if (isSimilarLocation(other, same)) {
        return true;
    }

    if (!safeCompare(text, other.text)) {
        return false;
    }

    if (!isSameOrCoreURI(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential) &&
           attributes.equals(other.attributes) &&
           elements.equals(other.elements);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same && other.getLocation() != null && other.getLocation().equals(getLocation());
}

private boolean isSameOrCoreURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();

    if (isCoreURI(thisURI)) {
        return isCoreURI(otherURI);
    }

    return safeCompare(thisURI, otherURI);
}

private boolean isCoreURI(String uri) {
    return uri == null || uri.isEmpty() || uri.equals(ProjectHelper.ANT_CORE_URI);
}

private static boolean safeCompare(Object obj1, Object obj2) {
    return (obj1 == null) ? (obj2 == null) : obj1.equals(obj2);
}