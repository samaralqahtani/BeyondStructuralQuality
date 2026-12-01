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
    
    // Allow two macro definitions with the same location
    // to be treated as similar - bugzilla 31215
    if (isSameLocationAs(other) && !same) {
        return true;
    }
    
    if (!isEqualText(other)) {
        return false;
    }
    
    if (!isEqualURI(other)) {
        return false;
    }
    
    return isEqualNestedSequential(other) 
        && isEqualAttributes(other) 
        && isEqualElements(other);
}

private boolean isEqualName(MacroDef other) {
    return name == null ? other.name == null : name.equals(other.name);
}

private boolean isSameLocationAs(MacroDef other) {
    return other.getLocation() != null && other.getLocation().equals(getLocation());
}

private boolean isEqualText(MacroDef other) {
    return text == null ? other.text == null : text.equals(other.text);
}

private boolean isEqualURI(MacroDef other) {
    String thisURI = getURI();
    String otherURI = other.getURI();
    
    boolean thisIsCoreURI = thisURI == null || thisURI.equals("") || thisURI.equals(ProjectHelper.ANT_CORE_URI);
    boolean otherIsCoreURI = otherURI == null || otherURI.equals("") || otherURI.equals(ProjectHelper.ANT_CORE_URI);
    
    if (thisIsCoreURI) {
        return otherIsCoreURI;
    } else {
        return thisURI.equals(otherURI);
    }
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