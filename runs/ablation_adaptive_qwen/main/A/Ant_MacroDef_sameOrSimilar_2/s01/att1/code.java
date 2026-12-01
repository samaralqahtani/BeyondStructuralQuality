private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }
    
    MacroDef other = (MacroDef) obj;
    
    if (!isEqual(name, other.name)) {
        return false;
    }
    
    // Allow two macro definitions with the same location
    // to be treated as similar - bugzilla 31215
    if (isSimilarLocation(other, same)) {
        return true;
    }
    
    if (!isEqual(text, other.text)) {
        return false;
    }
    
    if (!isEqualURI(other)) {
        return false;
    }
    
    return isEqualCollections(other);
}

private boolean isEqual(Object obj1, Object obj2) {
    if (obj1 == null) {
        return obj2 == null;
    }
    return obj1.equals(obj2);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same && other.getLocation() != null 
           && other.getLocation().equals(getLocation());
}

private boolean isEqualURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisIsCoreURI = isCoreURI(thisURI);
    boolean otherIsCoreURI = isCoreURI(otherURI);
    
    return thisIsCoreURI == otherIsCoreURI || 
           (thisURI != null && thisURI.equals(otherURI));
}

private boolean isCoreURI(String uri) {
    return uri == null || uri.equals("") || 
           uri.equals(ProjectHelper.ANT_CORE_URI);
}

private boolean isEqualCollections(MacroDef other) {
    return nestedSequential.similar(other.nestedSequential) &&
           attributes.equals(other.attributes) &&
           elements.equals(other.elements);
}