private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    
    if (!safeCompare(name, other.name)) {
        return false;
    }
    
    // Allow two macro definitions with the same location
    // to be treated as similar - bugzilla 31215
    if (isSameLocation(other, same)) {
        return true;
    }
    
    if (!safeCompare(text, other.text)) {
        return false;
    }
    
    if (!areURIsCompatible(other)) {
        return false;
    }
    
    return nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean isSameLocation(MacroDef other, boolean same) {
    return !same 
        && other.getLocation() != null 
        && other.getLocation().equals(getLocation());
}

private boolean areURIsCompatible(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisIsCore = isCoreURI(thisURI);
    boolean otherIsCore = isCoreURI(otherURI);
    
    if (thisIsCore && otherIsCore) {
        return true;
    }
    
    return safeCompare(thisURI, otherURI);
}

private boolean isCoreURI(String uri) {
    return uri == null || uri.equals("") || uri.equals(ProjectHelper.ANT_CORE_URI);
}