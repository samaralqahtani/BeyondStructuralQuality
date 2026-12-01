private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this || isSameLocation(obj, same)) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    return isSameName(other) && isSameText(other) && isSameURI(other) && isSameNestedSequential(other)
            && isSameAttributes(other) && isSameElements(other);
}

private boolean isSameName(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isSameLocation(Object obj, boolean same) {
    MacroDef other = (MacroDef) obj;
    return other.getLocation() != null && other.getLocation().equals(getLocation()) && !same;
}

private boolean isSameText(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean isSameURI(MacroDef other) {
    if (getURI() == null || getURI().equals("") || getURI().equals(ProjectHelper.ANT_CORE_URI)) {
        return other.getURI() == null || other.getURI().equals("") || other.getURI().equals(ProjectHelper.ANT_CORE_URI);
    } else {
        return getURI().equals(other.getURI());
    }
}

private boolean isSameNestedSequential(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential);
}

private boolean isSameAttributes(MacroDef other) {
    return attributes.equals(other.attributes);
}

private boolean isSameElements(MacroDef other) {
    return elements.equals(other.elements);
}