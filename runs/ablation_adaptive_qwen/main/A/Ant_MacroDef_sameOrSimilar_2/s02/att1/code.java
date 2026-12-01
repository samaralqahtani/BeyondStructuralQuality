private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    
    return isEqualName(other) 
        && isEqualText(other) 
        && isEqualUri(other) 
        && isEqualNestedSequential(other) 
        && isEqualAttributes(other) 
        && isEqualElements(other)
        && (same || !isSimilarOverride(other));
}

private boolean isEqualName(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isEqualText(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean isEqualUri(MacroDef other) {
    String uri = getURI();
    String otherUri = other.getURI();
    
    boolean isUriEmpty = uri == null || uri.equals("") || uri.equals(ProjectHelper.ANT_CORE_URI);
    boolean isOtherUriEmpty = otherUri == null || otherUri.equals("") || otherUri.equals(ProjectHelper.ANT_CORE_URI);
    
    if (isUriEmpty) {
        return isOtherUriEmpty;
    }
    
    return uri.equals(otherUri);
}

private boolean isEqualNestedSequential(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential);
}

private boolean isEqualAttributes(MacroDef other) {
    return attributes.equals(other.attributes);
}

private boolean isEqualElements(MacroDef other) {
    return elements.equals(other.elements);
}

private boolean isSimilarOverride(MacroDef other) {
    return other.getLocation() != null 
        && other.getLocation().equals(getLocation());
}