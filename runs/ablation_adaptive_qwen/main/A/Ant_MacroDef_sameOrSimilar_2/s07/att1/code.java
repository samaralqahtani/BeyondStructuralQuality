private boolean sameOrSimilar(Object obj, boolean same) {
    if (obj == this) {
        return true;
    }

    if (obj == null || !obj.getClass().equals(getClass())) {
        return false;
    }

    MacroDef other = (MacroDef) obj;
    
    if (!isEqualName(other)) {
        return false;
    }
    
    if (isSimilarLocation(other, same)) {
        return true;
    }
    
    return isEqualContent(other);
}

private boolean isEqualName(MacroDef other) {
    if (name == null) {
        return other.name == null;
    }
    return name.equals(other.name);
}

private boolean isSimilarLocation(MacroDef other, boolean same) {
    return !same && other.getLocation() != null 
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
    if (text == null) {
        return other.text == null;
    }
    return text.equals(other.text);
}

private boolean isEqualURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisIsCoreURI = isCoreURI(thisURI);
    boolean otherIsCoreURI = isCoreURI(otherURI);
    
    return thisIsCoreURI == otherIsCoreURI && 
           (thisIsCoreURI || thisURI.equals(otherURI));
}

private boolean isCoreURI(String uri) {
    return uri == null || uri.equals("") || uri.equals(ProjectHelper.ANT_CORE_URI);
}