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
    if (other.getLocation() != null
        && other.getLocation().equals(getLocation())
        && !same) {
        return true;
    }

    if (!safeCompare(text, other.text)) {
        return false;
    }

    if (!isSameURI(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean isSameURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisIsCore = (thisURI == null || thisURI.equals("") 
        || thisURI.equals(ProjectHelper.ANT_CORE_URI));
    boolean otherIsCore = (otherURI == null || otherURI.equals("") 
        || otherURI.equals(ProjectHelper.ANT_CORE_URI));
    
    if (thisIsCore) {
        return otherIsCore;
    } else {
        return thisURI.equals(otherURI);
    }
}