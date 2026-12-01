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
        && isEqualLocation(other, same)
        && nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean isEqualName(MacroDef other) {
    if (name == null) {
        return other.name == null;
    }
    return name.equals(other.name);
}

private boolean isEqualText(MacroDef other) {
    if (text == null) {
        return other.text == null;
    }
    return text.equals(other.text);
}

private boolean isEqualUri(MacroDef other) {
    String thisUri = getURI();
    String otherUri = other.getURI();
    
    boolean thisIsCoreUri = isCoreUri(thisUri);
    boolean otherIsCoreUri = isCoreUri(otherUri);
    
    return thisIsCoreUri == otherIsCoreUri || 
           (thisUri != null && thisUri.equals(otherUri));
}

private boolean isCoreUri(String uri) {
    return uri == null || uri.equals("") || uri.equals(ProjectHelper.ANT_CORE_URI);
}

private boolean isEqualLocation(MacroDef other, boolean same) {
    // Allow two macro definitions with the same location
    // to be treated as similar - bugzilla 31215
    return same || 
           other.getLocation() == null || 
           !other.getLocation().equals(getLocation());
}