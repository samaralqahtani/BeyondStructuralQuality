private boolean checkFile() {
    if (filepath == null) {
        return checkFile(file, filename);
    } else {
        return checkFilePaths();
    }
}

private boolean checkFilePaths() {
    String[] paths = filepath.list();
    for (int i = 0; i < paths.length; ++i) {
        log("Searching " + paths[i], Project.MSG_VERBOSE);
        File path = new File(paths[i]);
        
        if (checkDirectPathMatch(path, paths[i])) {
            return true;
        }
        
        if (checkParentDirectoryMatch(path)) {
            return true;
        }
        
        if (checkPathWithName(path)) {
            return true;
        }
        
        if (searchParents && checkParentHierarchy(path)) {
            return true;
        }
    }
    return false;
}

private boolean checkDirectPathMatch(File path, String pathString) {
    if (path.exists() && (filename.equals(pathString) || filename.equals(path.getName()))) {
        if (type == null) {
            log("Found: " + path, Project.MSG_VERBOSE);
            return true;
        } else if (type.isDir() && path.isDirectory()) {
            log("Found directory: " + path, Project.MSG_VERBOSE);
            return true;
        } else if (type.isFile() && path.isFile()) {
            log("Found file: " + path, Project.MSG_VERBOSE);
            return true;
        }
        // not the requested type
        return true; // returning true here to match original logic flow
    }
    return false;
}

private boolean checkParentDirectoryMatch(File path) {
    File parent = path.getParentFile();
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        if (type == null) {
            log("Found: " + parent, Project.MSG_VERBOSE);
            return true;
        } else if (type.isDir()) {
            log("Found directory: " + parent, Project.MSG_VERBOSE);
            return true;
        }
        // not the requested type
        return true; // returning true here to match original logic flow
    }
    return false;
}

private boolean checkPathWithName(File path) {
    if (path.exists() && path.isDirectory()) {
        if (checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }
    }
    return false;
}

private boolean checkParentHierarchy(File path) {
    File parent = path.getParentFile();
    while (parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    return false;
}