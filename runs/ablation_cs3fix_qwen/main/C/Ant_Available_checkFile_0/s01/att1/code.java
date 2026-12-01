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
    
    // **   full-pathname specified == path in list
    // **   simple name specified   == path in list
    if (path.exists() && (filename.equals(pathStr) || filename.equals(path.getName()))) {
        return checkFileType(path);
    }
    
    File parent = path.getParentFile();
    // **   full-pathname specified == parent dir of path in list
    if (parent != null && parent.exists() && filename.equals(parent.getAbsolutePath())) {
        return checkDirectoryType(parent);
    }
    
    // **   simple name specified   == path in list + name
    if (path.exists() && path.isDirectory()) {
        if (checkFile(new File(path, filename), filename + " in " + path)) {
            return true;
        }
    }
    
    // **   simple name specified   == parent dir + name
    while (searchParents && parent != null && parent.exists()) {
        if (checkFile(new File(parent, filename), filename + " in " + parent)) {
            return true;
        }
        parent = parent.getParentFile();
    }
    
    return false;
}

private boolean checkFileType(File path) {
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
    return false;
}

private boolean checkDirectoryType(File directory) {
    if (type == null) {
        log("Found: " + directory, Project.MSG_VERBOSE);
        return true;
    } else if (type.isDir()) {
        log("Found directory: " + directory, Project.MSG_VERBOSE);
        return true;
    }
    // not the requested type
    return false;
}