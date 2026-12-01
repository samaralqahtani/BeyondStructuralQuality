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

    if (!isSameUri(other)) {
        return false;
    }

    return nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean isSameUri(MacroDef other) {
    String thisUri = getURI();
    String otherUri = other.getURI();
    
    boolean thisIsCore = thisUri == null || thisUri.equals("") 
        || thisUri.equals(ProjectHelper.ANT_CORE_URI);
    boolean otherIsCore = otherUri == null || otherUri.equals("") 
        || otherUri.equals(ProjectHelper.ANT_CORE_URI);
    
    if (thisIsCore) {
        return otherIsCore;
    } else {
        return thisUri.equals(otherUri);
    }
}