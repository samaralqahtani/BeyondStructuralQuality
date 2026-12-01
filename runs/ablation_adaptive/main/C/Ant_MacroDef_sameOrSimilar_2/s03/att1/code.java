private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;

    if (!compareName(other)) {
        return false;
    }

    if (isLocationSimilar(other, same)) {
        return true;
    }

    if (!compareText(other)) {
        return false;
    }

    if (!compareURI(other)) {
        return false;
    }

    if (!nestedSequential.similar(other.nestedSequential)
        || !attributes.equals(other.attributes)
        || !elements.equals(other.elements)) {
        return false;
    }

    return true;
}

private boolean compareName(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isLocationSimilar(MacroDef other, boolean same) {
    return other.getLocation() != null
        && other.getLocation().equals(getLocation())
        && !same;
}

private boolean compareText(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean compareURI(MacroDef other) {
    if (getURI() == null || getURI().equals("") || getURI().equals(ProjectHelper.ANT_CORE_URI)) {
        return other.getURI() == null || other.getURI().equals("") || other.getURI().equals(ProjectHelper.ANT_CORE_URI);
    } else {
        return getURI().equals(other.getURI());
    }
}