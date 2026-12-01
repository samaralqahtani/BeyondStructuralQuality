private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        String[] paths = filepath.list();
        for (int i = 0; i < paths.length; ++i) {
            if (checkPath(paths[i])) {
                return true;
            }
        }
    }
    return false;
}

private boolean checkPath(String pathStr) {
    log("Searching " + pathStr, Project.MSG_VERBOSE);
    File path = new File(pathStr);
    
    // Check if path matches directly
    if (path.exists() && (filename.equals(pathStr) || filename.equals(path.getName()))) {
        return isValidType(path);
    }
    
    // Check parent directory match
    File parent = path.getParentFile();
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return isValidType(parent);
    }
    
    // Check file within directory
    if (path.exists() && path.isDirectory()) {
        if (checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }
    }
    
    // Search parents recursively
    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    
    return false;
}

private boolean isValidType(File fileToCheck) {
    if (type == null) {
        log("Found: " + fileToCheck, Project.MSG_VERBOSE);
        return true;
    } else if (type.isDir() && fileToCheck.isDirectory()) {
        log("Found directory: " + fileToCheck, Project.MSG_VERBOSE);
        return true;
    } else if (type.isFile() && fileToCheck.isFile()) {
        log("Found file: " + fileToCheck, Project.MSG_VERBOSE);
        return true;
    }
    return false;
}