private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    
    return isEqualName(other) 
        && (isSimilarLocation(other, same) || isEqualContent(other));
}

private boolean isEqualName(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same 
        && other.getLocation() != null 
        && other.getLocation().equals(getLocation());
}

private boolean isEqualContent(MacroDef other) {
    return isEqualText(other)
        && isEqualURI(other)
        && nestedSequential.similar(other.nestedSequential)
        && attributes.equals(other.attributes)
        && elements.equals(other.elements);
}

private boolean isEqualText(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean isEqualURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisURIMatchesCore = thisURI == null 
        || thisURI.equals("") 
        || thisURI.equals(ProjectHelper.ANT_CORE_URI);
        
    boolean otherURIMatchesCore = otherURI == null 
        || otherURI.equals("") 
        || otherURI.equals(ProjectHelper.ANT_CORE_URI);
    
    if (thisURIMatchesCore) {
        return otherURIMatchesCore;
    } else {
        return thisURI.equals(otherURI);
    }
}