private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    if (!compareObjects(name, other.name)) {
        return false;
    }

    if (isLocationSimilar(other, same)) {
        return true;
    }

    if (!compareObjects(text, other.text)) {
        return false;
    }

    if (!isURISimilar(other)) {
        return false;
    }

    if (!nestedSequential.similar(other.nestedSequential)
            || !attributes.equals(other.attributes)
            || !elements.equals(other.elements)) {
        return false;
    }

    return true;
}

private boolean compareObjects(Object obj1, Object obj2) {
    return obj1 == null ? obj2 == null : obj1.equals(obj2);
}

private boolean isLocationSimilar(MacroDef other, boolean same) {
    return other.getLocation() != null
            && other.getLocation().equals(getLocation())
            && !same;
}

private boolean isURISimilar(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();

    boolean isURINullOrEmpty = uri == null || uri.equals("");
    boolean isOtherURINullOrEmpty = otherUri == null || otherUri.equals("");

    if (isURINullOrEmpty || uri.equals(ProjectHelper.ANT_CORE_URI)) {
        if (!(isOtherURINullOrEmpty || otherUri.equals(ProjectHelper.ANT_CORE_URI))) {
            return false;
        }
    } else {
        if (!uri.equals(otherUri)) {
            return false;
        }
    }

    return true;
}