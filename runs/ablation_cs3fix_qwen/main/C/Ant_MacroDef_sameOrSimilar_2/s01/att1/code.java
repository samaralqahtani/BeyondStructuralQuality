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
    if (isSameLocation(other, same)) {
        return true;
    }

    if (!isEqual(text, other.text)) {
        return false;
    }

    if (!isEqualURI(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean isEqual(Object obj1, Object obj2) {
    if (obj1 == null) {
        return obj2 == null;
    }
    return obj1.equals(obj2);
}

private boolean isSameLocation(MacroDef other, boolean same) {
    return !same 
        && other.getLocation() != null 
        && other.getLocation().equals(getLocation());
}

private boolean isEqualURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisIsCore = thisURI == null 
        || thisURI.equals("") 
        || thisURI.equals(ProjectHelper.ANT_CORE_URI);
    
    boolean otherIsCore = otherURI == null 
        || otherURI.equals("") 
        || otherURI.equals(ProjectHelper.ANT_CORE_URI);
    
    if (thisIsCore) {
        return otherIsCore;
    }
    
    return thisURI.equals(otherURI);
}